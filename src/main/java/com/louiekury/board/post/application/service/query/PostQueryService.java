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
    public Page<PostDetailResultDto> getPosts(String boardUuid, int page, int size, String sort) {
        if (boardUuid.isBlank()) {
            throw new IllegalArgumentException("게시판 UUID를 입력해 주세요.");
        }
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("page는 0 이상, size는 1~100이어야 합니다.");
        }

        var pageable = PageRequest.of(page, size);
        return switch (sort) {
            case "latest" -> postQueryPort.findPostsByLatest(boardUuid, pageable);
            case "popular" -> postQueryPort.findPostsByPopular(boardUuid, pageable);
            default -> throw new IllegalArgumentException("sort는 latest 또는 popular여야 합니다.");
        };

    }

    @Override
    public PostDetailResultDto getPost(String postUuid) {
        return postQueryPort.findPost(postUuid);
    }
}
