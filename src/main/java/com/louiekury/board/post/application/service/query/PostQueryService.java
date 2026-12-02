package com.louiekury.board.post.application.service.query;

import com.louiekury.board.post.application.port.in.dto.PostDetailResultDto;
import com.louiekury.board.post.application.port.in.query.GetPostUseCase;
import com.louiekury.board.post.application.port.in.query.GetPostsUseCase;
import com.louiekury.board.post.application.port.out.PostQueryPort;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

@Service
public class PostQueryService implements GetPostsUseCase, GetPostUseCase {

    private final PostQueryPort postQueryPort;

    public PostQueryService(PostQueryPort postQueryPort) {
        this.postQueryPort = postQueryPort;
    }

    @Override
    public Page<PostDetailResultDto> getPosts(String boardUuid, String categoryId, int page, int size) {
        if (boardUuid.isBlank() || (categoryId != null && categoryId.isBlank())) {
            throw new IllegalArgumentException("게시판과 카테고리 식별자는 비워 둘 수 없습니다.");
        }
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("page는 0 이상, size는 1~100이어야 합니다.");
        }
        return postQueryPort.findPosts(boardUuid, categoryId, PageRequest.of(page, size));
    }

    @Override
    public PostDetailResultDto getPost(String postId) {
        return postQueryPort.findPost(postId);
    }
}
