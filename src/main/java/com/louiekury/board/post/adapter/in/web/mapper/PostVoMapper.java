package com.louiekury.board.post.adapter.in.web.mapper;

import com.louiekury.board.post.adapter.in.web.vo.AuthorResponseVo;
import com.louiekury.board.post.adapter.in.web.vo.CategoryResponseVo;
import com.louiekury.board.post.adapter.in.web.vo.CreatePostRequestVo;
import com.louiekury.board.post.adapter.in.web.vo.PostDetailResponseVo;
import com.louiekury.board.post.adapter.in.web.vo.PostPageResponseVo;
import com.louiekury.board.post.adapter.in.web.vo.PostSummaryResponseVo;
import com.louiekury.board.post.adapter.in.web.vo.UpdatePostRequestVo;
import com.louiekury.board.post.application.port.in.dto.CreatePostRequestDto;
import com.louiekury.board.post.application.port.in.dto.PostDetailResultDto;
import com.louiekury.board.post.application.port.in.dto.UpdatePostRequestDto;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

@Component
public class PostVoMapper {

    public CreatePostRequestDto toCreatePostDto(CreatePostRequestVo request) {
        return CreatePostRequestDto.builder()
                .boardUuid(request.getBoardUuid())
                .title(request.getTitle())
                .content(request.getContent())
                .build();
    }

    public UpdatePostRequestDto toUpdatePostDto(UpdatePostRequestVo request) {
        return new UpdatePostRequestDto(request.getTitle(), request.getContent());
    }

    public PostDetailResponseVo toPostDetailResponseVo(PostDetailResultDto result) {
        return new PostDetailResponseVo(toSummaryVo(result), result.getContent());
    }

    public PostPageResponseVo toPostPageResponseVo(Page<PostDetailResultDto> page) {
        return new PostPageResponseVo(page.map(this::toSummaryVo).getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages(), page.hasNext());
    }

    private PostSummaryResponseVo toSummaryVo(PostDetailResultDto result) {
        var author = new AuthorResponseVo(UUID.fromString(result.getAuthorUuid()), result.getNickname(), null);
        CategoryResponseVo category = result.getCategoryUuid() == null ? null
                : new CategoryResponseVo(result.getCategoryUuid(), result.getCategoryName());
        return new PostSummaryResponseVo(result.getPostUuid(), result.getBoardUuid(), category, result.getTitle(), author,
                result.getCreatedAt(), result.getUpdatedAt());
    }
}
