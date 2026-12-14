package com.louiekury.board.post.adapter.in.web.mapper;

import com.louiekury.board.post.adapter.in.web.vo.AuthorResponseVo;
import com.louiekury.board.post.adapter.in.web.vo.CategoryResponseVo;
import com.louiekury.board.post.adapter.in.web.vo.AttachPostImageRequestVo;
import com.louiekury.board.post.adapter.in.web.vo.CreatePostRequestVo;
import com.louiekury.board.post.adapter.in.web.vo.CreatePostResponseVo;
import com.louiekury.board.post.adapter.in.web.vo.GetPostDetailResponseVo;
import com.louiekury.board.post.adapter.in.web.vo.GetPostSummaryResponseVo;
import com.louiekury.board.post.adapter.in.web.vo.GetPostsRequestVo;
import com.louiekury.board.post.adapter.in.web.vo.PostDetailResponseVo;
import com.louiekury.board.post.adapter.in.web.vo.PostLikeResponseVo;
import com.louiekury.board.post.adapter.in.web.vo.PostPageResponseVo;
import com.louiekury.board.post.adapter.in.web.vo.PostSummaryResponseVo;
import com.louiekury.board.post.adapter.in.web.vo.ProfileMediaVo;
import com.louiekury.board.post.adapter.in.web.vo.UpdatePostRequestVo;
import com.louiekury.board.post.application.port.in.dto.AttachPostImageRequestDto;
import com.louiekury.board.post.application.port.in.dto.CreatePostRequestDto;
import com.louiekury.board.post.application.port.in.dto.CreatePostResponseDto;
import com.louiekury.board.post.application.port.in.dto.GetPostsRequestDto;
import com.louiekury.board.post.application.port.in.dto.PostLikeRequestDto;
import com.louiekury.board.post.application.port.in.dto.PostResponseDto;
import com.louiekury.board.post.application.port.in.dto.UpdatePostRequestDto;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

@Component
public class PostVoMapper {

    public AttachPostImageRequestDto toAttachPostImageRequestDto(
            String postUuid, UUID accountUuid, AttachPostImageRequestVo attachPostImageRequestVo) {
        return new AttachPostImageRequestDto(UUID.fromString(postUuid), accountUuid,
                UUID.fromString(attachPostImageRequestVo.getMediaId()));
    }

    public PostLikeRequestDto toPostLikeRequestDto(String postUuid, UUID actorUuid, String requestUuid, boolean requestedLiked) {
        return new PostLikeRequestDto(UUID.fromString(postUuid), actorUuid, UUID.fromString(requestUuid), requestedLiked);
    }

    public PostLikeResponseVo toPostLikeResponseVo(PostLikeRequestDto postLikeRequestDto) {
        return new PostLikeResponseVo(postLikeRequestDto.getRequestUuid(), postLikeRequestDto.isRequestedLiked());
    }

    public CreatePostRequestDto toCreatePostDto(CreatePostRequestVo createPostRequestVo, UUID accountUuid) {
        String categoryUuid = createPostRequestVo.getCategoryUuid();
        return CreatePostRequestDto.builder()
                .boardUuid(UUID.fromString(createPostRequestVo.getBoardUuid()))
                .categoryUuid(categoryUuid == null ? null : UUID.fromString(categoryUuid))
                .content(createPostRequestVo.getContent())
                .title(createPostRequestVo.getTitle())
                .accountUuid(accountUuid)
                .mediaIds(mediaIds(createPostRequestVo.getMediaIds()))
                .build();
    }

    private static List<UUID> mediaIds(List<String> mediaIds) {
        if (mediaIds == null || mediaIds.isEmpty()) {
            return List.of();
        }
        return mediaIds.stream().map(UUID::fromString).toList();
    }

    public UpdatePostRequestDto toUpdatePostDto(UpdatePostRequestVo updatePostRequestVo) {
        return new UpdatePostRequestDto(updatePostRequestVo.getTitle(), updatePostRequestVo.getContent(),
                updatePostRequestVo.getMediaIds() == null ? null : mediaIds(updatePostRequestVo.getMediaIds()));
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
        return new GetPostSummaryResponseVo(toSummaryVo(postResponseDto), postResponseDto.getViewCount(),
                postResponseDto.getLikeCount(), postResponseDto.getCommentCount(), postResponseDto.getLikedByMe());
    }

    public PostPageResponseVo toPostPageResponseVo(Page<PostResponseDto> postResponseDtoPage) {
        return new PostPageResponseVo(postResponseDtoPage.map(this::toGetPostSummaryResponseVo).getContent(),
                postResponseDtoPage.getNumber(), postResponseDtoPage.getSize(), postResponseDtoPage.getTotalElements(),
                postResponseDtoPage.getTotalPages(), postResponseDtoPage.hasNext());
    }

    private PostSummaryResponseVo toSummaryVo(PostResponseDto postResponseDto) {
        ProfileMediaVo profileMediaVo = postResponseDto.getProfileMediaId() == null ? null
                : new ProfileMediaVo(UUID.fromString(postResponseDto.getProfileMediaId()));
        AuthorResponseVo authorResponseVo = new AuthorResponseVo(
                UUID.fromString(postResponseDto.getAuthorUuid()), postResponseDto.getNickname(), profileMediaVo);
        CategoryResponseVo categoryResponseVo = postResponseDto.getCategoryUuid() == null ? null
                : new CategoryResponseVo(postResponseDto.getCategoryUuid(), postResponseDto.getCategoryName());
        return new PostSummaryResponseVo(postResponseDto.getPostUuid(), postResponseDto.getBoardUuid(), categoryResponseVo,
                postResponseDto.getTitle(), authorResponseVo, postResponseDto.getCreatedAt(), postResponseDto.getUpdatedAt());
    }
}
