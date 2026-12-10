package com.louiekury.board.post.application.service.query;

import com.louiekury.board.post.application.port.in.dto.GetPostsRequestDto;
import com.louiekury.board.post.application.port.in.dto.PostResponseDto;
import com.louiekury.board.post.application.port.in.query.GetPostUseCase;
import com.louiekury.board.post.application.port.in.query.GetPostsUseCase;
import com.louiekury.board.post.application.port.out.PostQueryPort;
import com.louiekury.board.post.domain.exception.InvalidPostFilterException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
public class PostQueryService implements GetPostsUseCase, GetPostUseCase {

    private final PostQueryPort postQueryPort;

    public PostQueryService(PostQueryPort postQueryPort) {
        this.postQueryPort = postQueryPort;
    }

    @Override
    public Page<PostResponseDto> getPosts(GetPostsRequestDto getPostsRequestDto) {
        int page = getPostsRequestDto.getPage();
        int size = getPostsRequestDto.getSize();
        if (page < 0 || size < 1 || size > 100) {
            throw new InvalidPostFilterException("page는 0 이상, size는 1~100이어야 합니다.");
        }

        Sort sort = switch (getPostsRequestDto.getSort()) {
            case "latest" -> Sort.by(Sort.Direction.DESC, "createdAt", "id");
            case "popular" -> Sort.by(Sort.Direction.DESC, "likeCount", "createdAt", "id");
            default -> throw new InvalidPostFilterException("sort는 latest 또는 popular여야 합니다.");
        };
        return postQueryPort.findPosts(getPostsRequestDto, PageRequest.of(page, size, sort));
    }

    @Override
    public PostResponseDto getPost(String postUuid, String accountUuid) {
        return postQueryPort.findPost(postUuid, accountUuid);
    }
}
