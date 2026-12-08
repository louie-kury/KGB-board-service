package com.louiekury.board.post.adapter.in.web.mapper;

import com.louiekury.board.post.adapter.in.web.vo.AuthorResponseVo;
import com.louiekury.board.post.adapter.in.web.vo.CategoryResponseVo;
import com.louiekury.board.post.adapter.in.web.vo.CreatePostRequestVo;
import com.louiekury.board.post.adapter.in.web.vo.CreatePostResponseVo;
import com.louiekury.board.post.adapter.in.web.vo.GetPostDetailResponseVo;
import com.louiekury.board.post.adapter.in.web.vo.GetPostSummaryResponseVo;
import com.louiekury.board.post.adapter.in.web.vo.GetPostsRequestVo;
import com.louiekury.board.post.adapter.in.web.vo.PostDetailResponseVo;
import com.louiekury.board.post.adapter.in.web.vo.PostPageResponseVo;
import com.louiekury.board.post.adapter.in.web.vo.PostSummaryResponseVo;
import com.louiekury.board.post.adapter.in.web.vo.UpdatePostRequestVo;
import com.louiekury.board.post.application.port.in.dto.CreatePostRequestDto;
import com.louiekury.board.post.application.port.in.dto.CreatePostResponseDto;
import com.louiekury.board.post.application.port.in.dto.GetPostsRequestDto;
import com.louiekury.board.post.application.port.in.dto.PostResponseDto;
import com.louiekury.board.post.application.port.in.dto.UpdatePostRequestDto;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

@Component
public class PostVoMapper {

    public CreatePostRequestDto toCreatePostDto(CreatePostRequestVo createPostRequestVo, UUID accountUuid,
                                               String idempotencyKey) {
        return CreatePostRequestDto.builder()
                .boardUuid(UUID.fromString(createPostRequestVo.getBoardUuid()))
                .categoryUuid(UUID.fromString(createPostRequestVo.getCategoryUuid()))
                .idempotencyKey(UUID.fromString(idempotencyKey))
                .content(createPostRequestVo.getContent())
                .title(createPostRequestVo.getTitle())
                .accountUuid(accountUuid)
                .build();
    }

    public UpdatePostRequestDto toUpdatePostDto(UpdatePostRequestVo updatePostRequestVo) {
        return new UpdatePostRequestDto(updatePostRequestVo.getTitle(), updatePostRequestVo.getContent());
    }

    public CreatePostResponseVo toCreatePostResponseVo(CreatePostResponseDto createPostResponseDto) {
        return new CreatePostResponseVo(toPostDetailResponseVo(createPostResponseDto.getPostResponseDto()),
                createPostResponseDto.getLikeCount(), createPostResponseDto.getCommentCount(),
                createPostResponseDto.isLikedByMe());
    }

    public PostDetailResponseVo toPostDetailResponseVo(PostResponseDto postResponseDto) {
        return new PostDetailResponseVo(toSummaryVo(postResponseDto), postResponseDto.getContent());
    }

    public GetPostsRequestDto toGetPostsRequestDto(GetPostsRequestVo getPostsRequestVo, UUID accountUuid) {
        return GetPostsRequestDto.builder().boardUuid(getPostsRequestVo.getBoardUuid())
                .authorUuid(getPostsRequestVo.getAuthorUuid()).categoryUuid(getPostsRequestVo.getCategoryUuid())
                .keyword(getPostsRequestVo.getQ()).accountUuid(accountUuid == null ? null : accountUuid.toString())
                .page(getPostsRequestVo.getPage()).size(getPostsRequestVo.getSize()).sort(getPostsRequestVo.getSort()).build();
    }

    public GetPostDetailResponseVo toGetPostDetailResponseVo(PostResponseDto postResponseDto) {
        return new GetPostDetailResponseVo(toGetPostSummaryResponseVo(postResponseDto), postResponseDto.getContent());
    }

    private GetPostSummaryResponseVo toGetPostSummaryResponseVo(PostResponseDto postResponseDto) {
        return new GetPostSummaryResponseVo(toSummaryVo(postResponseDto), postResponseDto.getLikeCount(),
                postResponseDto.getCommentCount(), postResponseDto.getLikedByMe());
    }

    public PostPageResponseVo toPostPageResponseVo(Page<PostResponseDto> postResponseDtoPage) {
        return new PostPageResponseVo(postResponseDtoPage.map(this::toGetPostSummaryResponseVo).getContent(),
                postResponseDtoPage.getNumber(), postResponseDtoPage.getSize(), postResponseDtoPage.getTotalElements(),
                postResponseDtoPage.getTotalPages(), postResponseDtoPage.hasNext());
    }

    private PostSummaryResponseVo toSummaryVo(PostResponseDto postResponseDto) {
        AuthorResponseVo authorResponseVo = new AuthorResponseVo(
                UUID.fromString(postResponseDto.getAuthorUuid()), postResponseDto.getNickname());
        CategoryResponseVo categoryResponseVo = postResponseDto.getCategoryUuid() == null ? null
                : new CategoryResponseVo(postResponseDto.getCategoryUuid(), postResponseDto.getCategoryName());
        return new PostSummaryResponseVo(postResponseDto.getPostUuid(), postResponseDto.getBoardUuid(), categoryResponseVo,
                postResponseDto.getTitle(), authorResponseVo, postResponseDto.getCreatedAt(), postResponseDto.getUpdatedAt());
    }
}
