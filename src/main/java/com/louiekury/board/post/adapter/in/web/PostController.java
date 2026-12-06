package com.louiekury.board.post.adapter.in.web;

import com.louiekury.board.common.UuidFormat;
import com.louiekury.board.common.response.BaseResponseEntity;
import com.louiekury.board.post.adapter.in.web.mapper.PostVoMapper;
import com.louiekury.board.post.adapter.in.web.vo.CreatePostRequestVo;
import com.louiekury.board.post.adapter.in.web.vo.PostDetailResponseVo;
import com.louiekury.board.post.adapter.in.web.vo.PostPageResponseVo;
import com.louiekury.board.post.adapter.in.web.vo.UpdatePostRequestVo;
import com.louiekury.board.post.application.port.in.command.CreatePostUseCase;
import com.louiekury.board.post.application.port.in.command.DeletePostUseCase;
import com.louiekury.board.post.application.port.in.command.UpdatePostUseCase;
import com.louiekury.board.post.application.port.in.dto.PostDetailResultDto;
import com.louiekury.board.post.application.port.in.query.GetPostUseCase;
import com.louiekury.board.post.application.port.in.query.GetPostsUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.Locale;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@Tag(name = "게시글")
@RestController
@RequestMapping("/api/posts")
public class PostController {

    private static final java.util.regex.Pattern ACCOUNT_UUID = java.util.regex.Pattern.compile(UuidFormat.REGEX);

    private final CreatePostUseCase createPostUseCase;
    private final UpdatePostUseCase updatePostUseCase;
    private final DeletePostUseCase deletePostUseCase;
    private final GetPostsUseCase getPostsUseCase;
    private final GetPostUseCase getPostUseCase;
    private final PostVoMapper postVoMapper;

    public PostController(CreatePostUseCase createPostUseCase, UpdatePostUseCase updatePostUseCase,
                          DeletePostUseCase deletePostUseCase, GetPostsUseCase getPostsUseCase,
                          GetPostUseCase getPostUseCase, PostVoMapper postVoMapper) {
        this.createPostUseCase = createPostUseCase;
        this.updatePostUseCase = updatePostUseCase;
        this.deletePostUseCase = deletePostUseCase;
        this.getPostsUseCase = getPostsUseCase;
        this.getPostUseCase = getPostUseCase;
        this.postVoMapper = postVoMapper;
    }

    // 게시글 목록 조회
    // 게시글 목록 조회는 최신순 인기도순으로 조회한다.
    @GetMapping
    @SecurityRequirements
    @Operation(summary = "게시글 목록 조회", description = "로그인 없이 최신순으로 조회합니다.")
    public BaseResponseEntity<PostPageResponseVo> getPosts(
            @RequestParam @Pattern(regexp = UuidFormat.REGEX) String boardUuid,
            @RequestParam(required = false) @Pattern(regexp = UuidFormat.REGEX) String categoryUuid,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        var posts = getPostsUseCase.getPosts(boardUuid, categoryUuid, page, size);
        return BaseResponseEntity.ok(postVoMapper.toPostPageResponseVo(posts));
    }

    @GetMapping("/{postUuid}")
    @SecurityRequirements
    @Operation(summary = "게시글 상세 조회", description = "로그인 없이 조회할 수 있습니다.")
    public BaseResponseEntity<PostDetailResponseVo> getPost(@PathVariable @Pattern(regexp = UuidFormat.REGEX) String postUuid) {
        return BaseResponseEntity.ok(postVoMapper.toPostDetailResponseVo(getPostUseCase.getPost(postUuid)));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "게시글 생성")
    public BaseResponseEntity<PostDetailResponseVo> createPost(
            @Valid @RequestBody CreatePostRequestVo request,
            @Parameter(hidden = true) @RequestHeader("X-Account-Id") String accountId) {
        PostDetailResultDto result = createPostUseCase.createPost(postVoMapper.toCreatePostDto(request), authorUuid(accountId));
        return BaseResponseEntity.created(postVoMapper.toPostDetailResponseVo(result), "게시글을 생성했습니다.");
    }

    @PatchMapping("/{postUuid}")
    @Operation(summary = "게시글 수정")
    public BaseResponseEntity<PostDetailResponseVo> updatePost(
            @PathVariable @Pattern(regexp = UuidFormat.REGEX) String postUuid, @Valid @RequestBody UpdatePostRequestVo request,
            @Parameter(hidden = true) @RequestHeader("X-Account-Id") String accountId) {
        PostDetailResultDto result = updatePostUseCase.updatePost(postUuid, postVoMapper.toUpdatePostDto(request), authorUuid(accountId));
        return BaseResponseEntity.ok(postVoMapper.toPostDetailResponseVo(result), "게시글을 수정했습니다.");
    }

    @DeleteMapping("/{postUuid}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "게시글 삭제")
    public void deletePost(@PathVariable @Pattern(regexp = UuidFormat.REGEX) String postUuid,
            @Parameter(hidden = true) @RequestHeader("X-Account-Id") String accountId) {
        deletePostUseCase.deletePost(postUuid, authorUuid(accountId));
    }

    private String authorUuid(String accountId) {
        if (!ACCOUNT_UUID.matcher(accountId).matches()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "X-Account-Id 헤더에 올바른 UUID가 필요합니다.");
        }
        return accountId.toLowerCase(Locale.ROOT);
    }
}
