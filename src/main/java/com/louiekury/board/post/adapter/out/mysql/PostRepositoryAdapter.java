package com.louiekury.board.post.adapter.out.mysql;

import com.louiekury.board.board.adapter.out.mysql.entity.BoardEntity;
import com.louiekury.board.board.adapter.out.mysql.repository.BoardRepository;
import com.louiekury.board.post.adapter.out.mysql.entity.CategoryEntity;
import com.louiekury.board.post.adapter.out.mysql.entity.MemberNicknameEntity;
import com.louiekury.board.post.adapter.out.mysql.entity.PostCreationSnapshot;
import com.louiekury.board.post.adapter.out.mysql.entity.PostEntity;
import com.louiekury.board.post.adapter.out.mysql.mapper.PostEntityMapper;
import com.louiekury.board.post.adapter.out.mysql.repository.CategoryRepository;
import com.louiekury.board.post.adapter.out.mysql.repository.MemberNicknameRepository;
import com.louiekury.board.post.adapter.out.mysql.repository.PostReadRepository;
import com.louiekury.board.post.adapter.out.mysql.repository.PostReadRepository.PostView;
import com.louiekury.board.post.adapter.out.mysql.repository.PostRepository;
import com.louiekury.board.post.application.port.in.dto.GetPostsRequestDto;
import com.louiekury.board.post.application.port.in.dto.PostResponseDto;
import com.louiekury.board.post.application.port.in.dto.UpdatePostRequestDto;
import com.louiekury.board.post.application.port.out.PostQueryPort;
import com.louiekury.board.post.application.port.out.PostRepositoryPort;
import com.louiekury.board.post.domain.exception.PostIdempotencyConflictException;
import com.louiekury.board.post.domain.exception.PostNotFoundException;
import com.louiekury.board.post.domain.exception.PostTargetNotFoundException;
import com.louiekury.board.post.domain.model.PostDomain;
import java.util.List;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Repository
public class PostRepositoryAdapter implements PostQueryPort, PostRepositoryPort {

    private final PostRepository postRepository;
    private final PostEntityMapper postEntityMapper;
    private final PostReadRepository postReadRepository;
    private final BoardRepository boardRepository;
    private final CategoryRepository categoryRepository;
    private final MemberNicknameRepository memberNicknameRepository;
    private final TransactionTemplate transactionTemplate;

    public PostRepositoryAdapter(PostRepository postRepository, PostEntityMapper postEntityMapper,
                                 PostReadRepository postReadRepository, BoardRepository boardRepository,
                                 CategoryRepository categoryRepository, MemberNicknameRepository memberNicknameRepository,
                                 PlatformTransactionManager platformTransactionManager) {
        this.postRepository = postRepository;
        this.postEntityMapper = postEntityMapper;
        this.postReadRepository = postReadRepository;
        this.boardRepository = boardRepository;
        this.categoryRepository = categoryRepository;
        this.memberNicknameRepository = memberNicknameRepository;
        this.transactionTemplate = new TransactionTemplate(platformTransactionManager);
    }

    @Override
    public PostResponseDto save(PostDomain postDomain) {
        try {
            return transactionTemplate.execute(status -> {
                PostEntity postEntity = postRepository.findByUuid(postDomain.getPostUuid())
                        .orElseGet(() -> insert(postDomain));
                return registrationResult(postDomain, postEntity);
            });
        } catch (DataIntegrityViolationException dataIntegrityViolationException) {
            if (!(dataIntegrityViolationException.getCause() instanceof ConstraintViolationException constraintViolationException)
                    || !isPostUuidConstraint(constraintViolationException.getConstraintName())) {
                throw dataIntegrityViolationException;
            }
            // 동시 등록에서 유일 키 충돌이 난 트랜잭션이 끝난 뒤 먼저 커밋한 요청의 결과를 확인한다.
            PostEntity postEntity = postRepository.findByUuid(postDomain.getPostUuid())
                    .orElseThrow(() -> dataIntegrityViolationException);
            return registrationResult(postDomain, postEntity);
        }
    }

    private boolean isPostUuidConstraint(String constraintName) {
        return "uk_post_uuid".equals(constraintName) || "post.uk_post_uuid".equals(constraintName);
    }

    private PostEntity insert(PostDomain postDomain) {
        BoardEntity boardEntity = boardRepository.findForPostCreation(postDomain.getBoardUuid())
                .orElseThrow(PostTargetNotFoundException::new);
        CategoryEntity categoryEntity = categoryRepository.findByUuid(postDomain.getCategoryUuid())
                .orElseThrow(() -> new PostTargetNotFoundException("카테고리를 찾을 수 없습니다."));
        String nickname = memberNicknameRepository.findById(postDomain.getAuthorUuid())
                .map(MemberNicknameEntity::getNickname).orElse("알 수 없는 사용자");
        PostCreationSnapshot postCreationSnapshot = new PostCreationSnapshot(
                postDomain.getTitle(), postDomain.getContent(), categoryEntity.getName(), nickname);
        PostEntity postEntity = postEntityMapper.toPost(postDomain, boardEntity.getUuid(), categoryEntity.getUuid(),
                postCreationSnapshot);
        return postRepository.saveAndFlush(postEntity);
    }

    private PostResponseDto registrationResult(PostDomain postDomain, PostEntity postEntity) {
        PostCreationSnapshot postCreationSnapshot = postEntity.getPostCreationSnapshot();
        if (postCreationSnapshot == null || !postDomain.getAuthorUuid().equalsIgnoreCase(postEntity.getAuthorUuid())
                || !postDomain.getBoardUuid().equalsIgnoreCase(postEntity.getBoardUuid())
                || !postDomain.getCategoryUuid().equalsIgnoreCase(postEntity.getCategoryUuid())
                || !postDomain.getTitle().equals(postCreationSnapshot.getTitle())
                || !postDomain.getContent().equals(postCreationSnapshot.getContent())) {
            throw new PostIdempotencyConflictException();
        }
        if (postEntity.getDeletedAt() != null) {
            throw new PostNotFoundException();
        }
        return PostResponseDto.builder().postUuid(postEntity.getUuid()).boardUuid(postEntity.getBoardUuid())
                .categoryUuid(postEntity.getCategoryUuid()).categoryName(postCreationSnapshot.getCategory())
                .authorUuid(postEntity.getAuthorUuid()).nickname(postCreationSnapshot.getNickname())
                .title(postCreationSnapshot.getTitle()).content(postCreationSnapshot.getContent())
                .createdAt(postEntity.getCreatedAt().atZone(PostDomain.TIME_ZONE).toOffsetDateTime()).build();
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
