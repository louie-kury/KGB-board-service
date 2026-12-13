package com.louiekury.board.post.adapter.out.mysql;

import org.springframework.beans.factory.annotation.Value;
import com.louiekury.board.board.adapter.out.mysql.entity.BoardEntity;
import com.louiekury.board.board.adapter.out.mysql.repository.BoardRepository;
import com.louiekury.board.category.adapter.out.mysql.entity.CategoryEntity;
import com.louiekury.board.category.adapter.out.mysql.repository.CategoryRepository;
import com.louiekury.board.post.adapter.out.mysql.entity.PostEntity;
import com.louiekury.board.post.adapter.out.mysql.mapper.PostEntityMapper;
import com.louiekury.board.post.adapter.out.mysql.repository.PostReadRepository;
import com.louiekury.board.post.adapter.out.mysql.repository.PostReadRepository.PostView;
import com.louiekury.board.post.adapter.out.mysql.repository.PostRepository;
import com.louiekury.board.post.application.port.in.dto.GetPostsRequestDto;
import com.louiekury.board.post.application.port.in.dto.PostResponseDto;
import com.louiekury.board.post.application.port.in.dto.UpdatePostRequestDto;
import com.louiekury.board.post.application.port.out.PostQueryPort;
import com.louiekury.board.post.application.port.out.PostRepositoryPort;
import com.louiekury.board.post.domain.exception.PostNotFoundException;
import com.louiekury.board.post.domain.exception.PostTargetNotFoundException;
import com.louiekury.board.post.domain.exception.PostUpdateForbiddenException;
import com.louiekury.board.post.domain.model.PostDomain;
import com.louiekury.board.post.adapter.out.mysql.entity.PostAttachmentCleanupEntity;
import com.louiekury.board.post.adapter.out.mysql.repository.PostAttachmentCleanupRepository;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class PostRepositoryAdapter implements PostQueryPort, PostRepositoryPort {

    private final boolean replacementEnabled;
    private final PostAttachmentCleanupRepository postAttachmentCleanupRepository;
    private final PostRepository postRepository;
    private final PostEntityMapper postEntityMapper;
    private final PostReadRepository postReadRepository;
    private final BoardRepository boardRepository;
    private final CategoryRepository categoryRepository;

    public PostRepositoryAdapter(PostRepository postRepository, PostEntityMapper postEntityMapper,
                                 PostReadRepository postReadRepository, BoardRepository boardRepository,
                                 CategoryRepository categoryRepository, PostAttachmentCleanupRepository postAttachmentCleanupRepository,
                                 @Value("${media.replacement-enabled:false}") boolean replacementEnabled) {
        this.replacementEnabled = replacementEnabled;
        this.postAttachmentCleanupRepository = postAttachmentCleanupRepository;
        this.postRepository = postRepository;
        this.postEntityMapper = postEntityMapper;
        this.postReadRepository = postReadRepository;
        this.boardRepository = boardRepository;
        this.categoryRepository = categoryRepository;
    }

    @Override
    @Transactional
    public PostResponseDto save(PostDomain postDomain) {
        BoardEntity boardEntity = boardRepository.findForPostCreation(postDomain.getBoardUuid())
                .orElseThrow(PostTargetNotFoundException::new);
        String categoryUuid = postDomain.getCategoryUuid();
        if (categoryUuid != null) {
            categoryUuid = categoryRepository.findForPostCreation(categoryUuid)
                    .map(CategoryEntity::getUuid)
                    .orElseThrow(() -> new PostTargetNotFoundException("카테고리를 찾을 수 없습니다."));
        }
        PostEntity postEntity = postEntityMapper.toPost(postDomain, boardEntity.getUuid(), categoryUuid);
        postRepository.saveAndFlush(postEntity);
        return findPost(postEntity.getUuid(), postDomain.getAuthorUuid());
    }

    @Override
    @Transactional
    public PostResponseDto update(String postUuid, String authorUuid, UpdatePostRequestDto updatePostRequestDto) {
        PostEntity postEntity = postRepository.findByUuidAndDeletedAtIsNull(postUuid)
                .orElseThrow(PostNotFoundException::new);
        if (!postEntity.getAuthorUuid().equalsIgnoreCase(authorUuid)) {
            throw new PostUpdateForbiddenException();
        }
        postEntity.update(updatePostRequestDto.getTitle(), updatePostRequestDto.getContent(), PostDomain.now().toLocalDateTime());
        return findPost(postUuid, authorUuid);
    }

    @Override
    public void lockForImageAttachment(String postUuid, String authorUuid) {
        findOwnedPost(postUuid, authorUuid);
    }

    @Override
    @Transactional
    public void delete(String postUuid, String authorUuid) {
        findOwnedPost(postUuid, authorUuid).softDelete(PostDomain.now().toLocalDateTime());
        if (replacementEnabled) {
            postAttachmentCleanupRepository.save(new PostAttachmentCleanupEntity(postUuid, authorUuid));
        }
    }

    private PostEntity findOwnedPost(String postUuid, String authorUuid) {
        return postRepository.findByUuidAndAuthorUuidAndDeletedAtIsNull(postUuid, authorUuid)
                .orElseThrow(PostNotFoundException::new);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PostResponseDto> findPosts(GetPostsRequestDto getPostsRequestDto, Pageable pageable) {
        String boardUuid = getPostsRequestDto.getBoardUuid();
        String categoryUuid = getPostsRequestDto.getCategoryUuid();
        if (!boardRepository.existsByUuid(boardUuid)) {
            throw new PostTargetNotFoundException();
        }
        if (categoryUuid != null && !categoryRepository.existsByUuid(categoryUuid)) {
            throw new PostTargetNotFoundException("카테고리를 찾을 수 없습니다.");
        }
        String authorUuid = getPostsRequestDto.getAuthorUuid();
        String keyword = getPostsRequestDto.getKeyword();
        long totalElements = postReadRepository.countPosts(boardUuid, categoryUuid, authorUuid, keyword);
        if (pageable.getOffset() >= totalElements) {
            return new PageImpl<>(List.of(), pageable, totalElements);
        }
        List<PostView> postViewList = postReadRepository.findPosts(boardUuid, categoryUuid, authorUuid, keyword,
                getPostsRequestDto.getAccountUuid(), pageable);
        return new PageImpl<>(postViewList.stream().map(PostView::toResponseDto).toList(), pageable, totalElements);
    }

    @Override
    @Transactional(readOnly = true)
    public PostResponseDto findPost(String postUuid, String accountUuid) {
        return postReadRepository.findDetail(postUuid, accountUuid).orElseThrow(PostNotFoundException::new).toResponseDto();
    }
}
