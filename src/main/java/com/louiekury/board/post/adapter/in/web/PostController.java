package com.louiekury.board.post.adapter.in.web;

import com.louiekury.board.common.UuidFormat;
import com.louiekury.board.common.response.BaseResponseEntity;
import com.louiekury.board.post.adapter.in.web.mapper.PostVoMapper;
import com.louiekury.board.post.adapter.in.web.vo.CreatePostRequestVo;
import com.louiekury.board.post.adapter.in.web.vo.CreatePostResponseVo;
import com.louiekury.board.post.adapter.in.web.vo.GetPostDetailResponseVo;
import com.louiekury.board.post.adapter.in.web.vo.GetPostsRequestVo;
import com.louiekury.board.post.adapter.in.web.vo.PostDetailResponseVo;
import com.louiekury.board.post.adapter.in.web.vo.PostPageResponseVo;
import com.louiekury.board.post.adapter.in.web.vo.UpdatePostRequestVo;
import com.louiekury.board.post.application.port.in.command.CreatePostUseCase;
import com.louiekury.board.post.application.port.in.command.DeletePostUseCase;
import com.louiekury.board.post.application.port.in.command.UpdatePostUseCase;
import com.louiekury.board.post.application.port.in.dto.CreatePostRequestDto;
import com.louiekury.board.post.application.port.in.dto.CreatePostResponseDto;
import com.louiekury.board.post.application.port.in.dto.GetPostsRequestDto;
import com.louiekury.board.post.application.port.in.dto.PostResponseDto;
import com.louiekury.board.post.application.port.in.query.GetPostUseCase;
import com.louiekury.board.post.application.port.in.query.GetPostsUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import java.util.UUID;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.server.ResponseStatusException;

@Tag(name = "게시글")
@RestController
@RequestMapping("/api/posts")
public class PostController {

    private static final java.util.regex.Pattern ACCOUNT_UUID = java.util.regex.Pattern.compile(UuidFormat.REGEX);
    private static final String ACCOUNT_HEADER = "X-Account-Id";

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

    /**
     * 게시글 목록 조회 · GET /posts
     *
     * 요청
     * <pre>{@code
     * GET /board-service/api/posts
     * 헤더  Authorization: Bearer <String> (선택, 비회원은 생략)
     * 쿼리  boardUuid: UUID (필수)
     *       page: Integer (선택, 기본 0, 0 이상)
     *       size: Integer (선택, 기본 20, 1~100)
     *       sort: String (선택, latest=최신순·기본값, popular=좋아요순·동률이면 최신순)
     *       categoryUuid: UUID (선택, 카테고리 필터)
     *       q: String (선택, 본문·작성자 검색)
     *       authorUuid: UUID (선택, 작성자 필터)
     * 본문  없음
     * }</pre>
     *
     * <p>목표 응답
     * <pre>{@code
     * HTTP/1.1 200 OK
     * {
     *   "status": 200,
     *   "message": "요청에 성공했습니다.",
     *   "data": {
     *     "content": [
     *       {
     *         "postUuid": "UUID",
     *         "boardUuid": "UUID",
     *         "category": {"categoryUuid": "UUID", "name": "String"} | null,
     *         "title": "String",
     *         "author": {
     *           "memberUuid": "UUID",
     *           "nickname": "String"
     *         },
     *         "likeCount": Long,
     *         "commentCount": Long,
     *         "likedByMe": Boolean | null,
     *         "createdAt": "OffsetDateTime",
     *         "updatedAt": "OffsetDateTime" | null
     *       }
     *     ],
     *     "page": Integer,
     *     "size": Integer,
     *     "totalElements": Long,
     *     "totalPages": Integer,
     *     "hasNext": Boolean
     *   }
     * }
     * }</pre>
     * 결과가 없으면 content는 []이고, 비회원의 likedByMe는 null이다.
     */
    @GetMapping
    @SecurityRequirements
    @Operation(summary = "게시글 목록 조회", description = "로그인 없이 게시글 목록을 조회합니다. 기본 정렬은 최신순입니다.")
    public BaseResponseEntity<PostPageResponseVo> getPosts(
            @Parameter(hidden = true) @RequestHeader(value = ACCOUNT_HEADER, required = false) UUID accountUuid,
            @Valid @ParameterObject @ModelAttribute GetPostsRequestVo getPostsRequestVo
    ) {
        GetPostsRequestDto getPostsRequestDto = postVoMapper.toGetPostsRequestDto(getPostsRequestVo, accountUuid);
        Page<PostResponseDto> postResponseDtoPage = getPostsUseCase.getPosts(getPostsRequestDto);
        return BaseResponseEntity.ok(postVoMapper.toPostPageResponseVo(postResponseDtoPage));
    }

    /**
     * 게시글 상세 조회 · GET /posts/{postUuid}
     *
     * 요청
     * <pre>{@code
     * GET /board-service/api/posts/{postUuid}
     * 경로  postUuid: UUID (필수)
     * 헤더  Authorization: Bearer <String> (선택, 비회원은 생략)
     * 본문  없음
     * }</pre>
     *
     * <p>목표 응답
     * <pre>{@code
     * HTTP/1.1 200 OK
     * {
     *   "status": 200,
     *   "message": "요청에 성공했습니다.",
     *   "data": {
     *     "postUuid": "UUID",
     *     "boardUuid": "UUID",
     *     "category": {"categoryUuid": "UUID", "name": "String"} | null,
     *     "title": "String",
     *     "author": {
     *       "memberUuid": "UUID",
     *       "nickname": "String"
     *     },
     *     "likeCount": Long,
     *     "commentCount": Long,
     *     "likedByMe": Boolean | null,
     *     "createdAt": "OffsetDateTime",
     *     "updatedAt": "OffsetDateTime" | null,
     *     "content": "String"
     *   }
     * }
     * }</pre>
     * content는 전체 본문이다. 공개할 수 없는 글은 404다.
     */
    @GetMapping("/{postUuid}")
    @SecurityRequirements
    @Operation(summary = "게시글 상세 조회", description = "로그인 없이 조회할 수 있습니다.")
    public BaseResponseEntity<GetPostDetailResponseVo> getPost(
            @PathVariable @Pattern(regexp = UuidFormat.REGEX) String postUuid,
            @Parameter(hidden = true) @RequestHeader(value = ACCOUNT_HEADER, required = false) UUID accountUuid) {
        PostResponseDto postResponseDto = getPostUseCase.getPost(postUuid, accountUuid == null ? null : accountUuid.toString());
        return BaseResponseEntity.ok(postVoMapper.toGetPostDetailResponseVo(postResponseDto));
    }

    /**
     * 게시글 등록 · POST /posts
     *
     * 요청
     * <pre>{@code
     * POST /board-service/api/posts
     * 헤더  Authorization: Bearer <String> (필수)
     * 헤더  Content-Type: application/json (필수)
     * 헤더  Idempotency-Key: UUID (필수, 같은 등록을 재시도할 때 재사용)
     * 본문
     * {
     *   "boardUuid": "UUID",      // 필수
     *   "categoryUuid": "UUID",   // 필수
     *   "title": "String",        // 필수, 1~200자
     *   "content": "String"       // 필수, UTF-8 최대 65,535바이트
     * }
     * }</pre>
     *
     * <p>응답
     * <pre>{@code
     * HTTP/1.1 201 Created
     * {
     *   "status": 201,
     *   "message": "게시글을 생성했습니다.",
     *   "data": {
     *     "postUuid": "UUID",
     *     "boardUuid": "UUID",
     *     "category": {"categoryUuid": "UUID", "name": "String"},
     *     "title": "String",
     *     "author": {
     *       "memberUuid": "UUID",
     *       "nickname": "String"
     *     },
     *     "likeCount": 0,
     *     "commentCount": 0,
     *     "likedByMe": false,
     *     "createdAt": "OffsetDateTime",
     *     "updatedAt": null,
     *     "content": "String"
     *   }
     * }
     * }</pre>
     * 생성한 글의 식별자는 data.postUuid이며, 최초 등록 시 updatedAt은 null이다.
     */
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "게시글 등록")
    public BaseResponseEntity<CreatePostResponseVo> createPost(
            @Parameter(hidden = true) @RequestHeader(ACCOUNT_HEADER) UUID accountUuid,
            @RequestHeader("Idempotency-Key") @Pattern(regexp = UuidFormat.REGEX) String idempotencyKey, // 멱등성 키
            @Valid @RequestBody CreatePostRequestVo createPostRequestVo) {
        CreatePostRequestDto createPostRequestDto = postVoMapper.toCreatePostDto(createPostRequestVo, accountUuid, idempotencyKey);
        CreatePostResponseDto createPostResponseDto = createPostUseCase.createPost(createPostRequestDto);
        return BaseResponseEntity.created(postVoMapper.toCreatePostResponseVo(createPostResponseDto), "게시글을 생성했습니다.");
    }

    /**
     * 게시글 수정 · PATCH /posts/{postUuid}
     *
     * 현재는 title 또는 content를 하나 이상 보낸다. 빈 객체와 두 필드의 명시적인 null은 400이다.
     * 요청
     * <pre>{@code
     * PATCH /board-service/api/posts/{postUuid}
     * 경로  postUuid: UUID (필수)
     * 헤더  Authorization: Bearer <String> (필수) · 작성자
     * 헤더  Content-Type: application/json (필수)
     * 본문
     * {
     *   "title": "String",        // 선택, 1~200자
     *   "content": "String"       // 선택, UTF-8 최대 65,535바이트
     * }
     * }</pre>
     *
     * <p>목표 응답
     * <pre>{@code
     * HTTP/1.1 200 OK
     * {
     *   "status": 200,
     *   "message": "게시글을 수정했습니다.",
     *   "data": {
     *     "postUuid": "UUID",
     *     "boardUuid": "UUID",
     *     "category": {"categoryUuid": "UUID", "name": "String"} | null,
     *     "title": "String",
     *     "author": {
     *       "memberUuid": "UUID",
     *       "nickname": "String"
     *     },
     *     "likeCount": Long,
     *     "commentCount": Long,
     *     "likedByMe": Boolean | null,
     *     "createdAt": "OffsetDateTime",
     *     "updatedAt": "OffsetDateTime" | null,
     *     "content": "String"
     *   }
     * }
     * }</pre>
     * 수정된 글의 전체 상세를 반환한다. 글이 없거나 작성자가 다르면 404다.
     */
    @PatchMapping("/{postUuid}")
    @Operation(summary = "게시글 수정")
    public BaseResponseEntity<PostDetailResponseVo> updatePost(
            @PathVariable @Pattern(regexp = UuidFormat.REGEX) String postUuid,
            @Valid @RequestBody UpdatePostRequestVo updatePostRequestVo,
            @Parameter(hidden = true) @RequestHeader(ACCOUNT_HEADER) UUID accountUuid) {
        PostResponseDto postResponseDto = updatePostUseCase.updatePost(
                postUuid, postVoMapper.toUpdatePostDto(updatePostRequestVo), accountUuid.toString());
        return BaseResponseEntity.ok(postVoMapper.toPostDetailResponseVo(postResponseDto), "게시글을 수정했습니다.");
    }

    /**
     * 게시글 삭제 · DELETE /posts/{postUuid}
     *
     * 요청
     * <pre>{@code
     * DELETE /board-service/api/posts/{postUuid}
     * 경로  postUuid: UUID (필수)
     * 헤더  Authorization: Bearer <String> (필수) · 작성자
     * 본문  없음
     * }</pre>
     *
     * <p>응답
     * <pre>{@code
     * HTTP/1.1 204 No Content
     * 본문  없음 (0바이트)
     * }</pre>
     * 글이 없거나 이미 삭제됐거나 작성자가 다르면 404다.
     */
    @DeleteMapping("/{postUuid}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "게시글 삭제")
    public void deletePost(@PathVariable @Pattern(regexp = UuidFormat.REGEX) String postUuid,
            @Parameter(hidden = true) @RequestHeader(ACCOUNT_HEADER) UUID accountUuid) {
        deletePostUseCase.deletePost(postUuid, accountUuid.toString());
    }

    // UUID 변환기가 허용하는 축약형(1-1-1-1-1)도 인증 헤더에서는 401로 거절한다.
    @InitBinder(ACCOUNT_HEADER)
    void validateAccountHeader(WebRequest webRequest) {
        String[] accountHeaderValues = webRequest.getHeaderValues(ACCOUNT_HEADER);
        if (accountHeaderValues != null
                && (accountHeaderValues.length != 1 || !ACCOUNT_UUID.matcher(accountHeaderValues[0]).matches())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "X-Account-Id 헤더에 올바른 UUID가 필요합니다.");
        }
    }

    /*
     * TODO(신규) 좋아요 등록 · PUT /posts/{postUuid}/like
     *
     * 요청
     * PUT /board-service/api/posts/{postUuid}/like
     * 경로  postUuid: UUID (필수)
     * 헤더  Authorization: Bearer <String> (필수)
     * 헤더  Idempotency-Key: UUID (필수, 등록 동작마다 새 키를 생성하고 재시도 시 재사용)
     * 본문  없음
     *
     * 목표 응답
     * HTTP/1.1 202 Accepted
     * {
     *   "data": {
     *     "requestUuid": "UUID",
     *     "requestedLiked": true
     *   }
     * }
     * requestUuid는 요청 키와 같고 requestedLiked는 Boolean 고정값 true다. Kafka 기록 확인 실패 시 503이며 같은 키로 재시도한다.
     */

    /*
     * TODO(신규) 좋아요 취소 · DELETE /posts/{postUuid}/like
     *
     * 요청
     * DELETE /board-service/api/posts/{postUuid}/like
     * 경로  postUuid: UUID (필수)
     * 헤더  Authorization: Bearer <String> (필수)
     * 헤더  Idempotency-Key: UUID (필수, 취소 동작마다 새 키를 생성하고 재시도 시 재사용)
     * 본문  없음
     *
     * 목표 응답
     * HTTP/1.1 202 Accepted
     * {
     *   "data": {
     *     "requestUuid": "UUID",
     *     "requestedLiked": false
     *   }
     * }
     * requestUuid는 요청 키와 같고 requestedLiked는 Boolean 고정값 false다. Kafka 기록 확인 실패 시 503이며 같은 키로 재시도한다.
     */
}
