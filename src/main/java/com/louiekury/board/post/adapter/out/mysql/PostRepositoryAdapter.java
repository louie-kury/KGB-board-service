package com.louiekury.board.post.adapter.out.mysql;

import com.louiekury.board.post.adapter.out.mysql.entity.PostEntity;
import com.louiekury.board.post.adapter.out.mysql.mapper.PostEntityMapper;
import com.louiekury.board.post.adapter.out.mysql.repository.PostReadRepository;
import com.louiekury.board.post.adapter.out.mysql.repository.PostRepository;
import com.louiekury.board.post.application.port.in.dto.PostDetailResultDto;
import com.louiekury.board.post.application.port.in.dto.UpdatePostRequestDto;
import com.louiekury.board.post.application.port.out.PostQueryPort;
import com.louiekury.board.post.application.port.out.PostRepositoryPort;
import com.louiekury.board.post.domain.exception.PostNotFoundException;
import com.louiekury.board.post.domain.exception.PostTargetNotFoundException;
import com.louiekury.board.post.domain.model.PostDomain;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class PostRepositoryAdapter implements PostQueryPort, PostRepositoryPort {

    private final JdbcClient jdbc;
    private final PostRepository postRepository;
    private final PostEntityMapper postEntityMapper;
    private final PostReadRepository postReadRepository;

    public PostRepositoryAdapter(JdbcClient jdbc, PostRepository postRepository,
                                 PostEntityMapper postEntityMapper, PostReadRepository postReadRepository) {
        this.jdbc = jdbc;
        this.postRepository = postRepository;
        this.postEntityMapper = postEntityMapper;
        this.postReadRepository = postReadRepository;
    }

    @Override
    @Transactional
    public PostDetailResultDto save(PostDomain post) {
        PostEntity entity = jdbc.sql("""
                SELECT b.uuid AS board_uuid, c.uuid AS category_uuid
                FROM board b CROSS JOIN category c
                WHERE b.uuid = :board AND c.uuid = :category FOR SHARE
                """)
                .param("board", post.getBoardUuid())
                .param("category", post.getCategoryUuid())
                .query((row, index) -> postEntityMapper.toPost(post, row.getString("board_uuid"), row.getString("category_uuid")))
                .optional().orElseThrow(PostTargetNotFoundException::new);
        postRepository.saveAndFlush(entity);
        return postReadRepository.findDetail(post.getUuid());
    }

    @Override
    @Transactional
    public PostDetailResultDto update(String postUuid, String authorUuid, UpdatePostRequestDto request) {
        PostEntity post = findOwnedPost(postUuid, authorUuid);
        post.update(request.getTitle(), request.getContent(), PostDomain.now().toLocalDateTime());
        postRepository.flush();
        return postReadRepository.findDetail(post.getUuid());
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
    public Page<PostDetailResultDto> findPosts(String boardUuid, String categoryUuid, Pageable page) {
        return postReadRepository.findPosts(boardUuid, categoryUuid, page);
    }

    @Override
    @Transactional(readOnly = true)
    public PostDetailResultDto findPost(String postUuid) {
        return postReadRepository.findDetail(postUuid);
    }
}
