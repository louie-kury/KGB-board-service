package com.louiekury.board.post.adapter.out.mysql;

import com.louiekury.board.board.adapter.out.mysql.entity.BoardEntity;
import com.louiekury.board.board.adapter.out.mysql.repository.BoardRepository;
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
import com.louiekury.board.post.domain.model.PostDomain;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class PostRepositoryAdapter implements PostQueryPort, PostRepositoryPort {

    private final PostRepository postRepository;
    private final PostEntityMapper postEntityMapper;
    private final PostReadRepository postReadRepository;
    private final BoardRepository boardRepository;

    public PostRepositoryAdapter(PostRepository postRepository, PostEntityMapper postEntityMapper,
                                 PostReadRepository postReadRepository, BoardRepository boardRepository) {
        this.postRepository = postRepository;
        this.postEntityMapper = postEntityMapper;
        this.postReadRepository = postReadRepository;
        this.boardRepository = boardRepository;
    }

    @Override
    @Transactional
    public PostResponseDto save(PostDomain postDomain) {
        BoardEntity boardEntity = boardRepository.findForPostCreation(postDomain.getBoardUuid())
                .orElseThrow(PostTargetNotFoundException::new);
        PostEntity postEntity = postEntityMapper.toPost(postDomain, boardEntity.getUuid());
        postRepository.saveAndFlush(postEntity);
        return findPost(postEntity.getUuid(), postDomain.getAuthorUuid());
    }

    @Override
    @Transactional
    public PostResponseDto update(String postUuid, String authorUuid, UpdatePostRequestDto updatePostRequestDto) {
        PostEntity postEntity = findOwnedPost(postUuid, authorUuid);
        postEntity.update(updatePostRequestDto.getTitle(), updatePostRequestDto.getContent(), PostDomain.now().toLocalDateTime());
        return findPost(postUuid, authorUuid);
    }

    @Override
    @Transactional
    public void delete(String postUuid, String authorUuid) {
        findOwnedPost(postUuid, authorUuid).softDelete(PostDomain.now().toLocalDateTime());
    }

    private PostEntity findOwnedPost(String postUuid, String authorUuid) {
        return postRepository.findByUuidAndAuthorUuidAndDeletedAtIsNull(postUuid, authorUuid)
                .orElseThrow(PostNotFoundException::new);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PostResponseDto> findPosts(GetPostsRequestDto getPostsRequestDto, Pageable pageable) {
        String boardUuid = getPostsRequestDto.getBoardUuid();
        if (!boardRepository.existsByUuid(boardUuid)) {
            throw new PostTargetNotFoundException();
        }
        String authorUuid = getPostsRequestDto.getAuthorUuid();
        String keyword = getPostsRequestDto.getKeyword();
        long totalElements = postReadRepository.countPosts(boardUuid, authorUuid, keyword);
        if (pageable.getOffset() >= totalElements) {
            return new PageImpl<>(List.of(), pageable, totalElements);
        }
        List<PostView> postViewList = postReadRepository.findPosts(boardUuid, authorUuid, keyword,
                getPostsRequestDto.getAccountUuid(), pageable);
        return new PageImpl<>(postViewList.stream().map(PostView::toResponseDto).toList(), pageable, totalElements);
    }

    @Override
    @Transactional(readOnly = true)
    public PostResponseDto findPost(String postUuid, String accountUuid) {
        return postReadRepository.findDetail(postUuid, accountUuid).orElseThrow(PostNotFoundException::new).toResponseDto();
    }
}
