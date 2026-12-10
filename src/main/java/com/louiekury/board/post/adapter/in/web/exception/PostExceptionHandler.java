package com.louiekury.board.post.adapter.in.web.exception;

import com.louiekury.board.post.adapter.in.web.vo.PostErrorResponseVo;
import com.louiekury.board.post.domain.exception.InvalidPostFilterException;
import com.louiekury.board.post.domain.exception.PostImageLinkException;
import com.louiekury.board.post.adapter.in.web.PostController;
import com.louiekury.board.post.domain.exception.PostNotFoundException;
import com.louiekury.board.post.domain.exception.PostLikeUnavailableException;
import com.louiekury.board.post.domain.exception.PostTargetNotFoundException;
import com.louiekury.board.post.domain.exception.PostUpdateForbiddenException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice(assignableTypes = PostController.class)
public class PostExceptionHandler {

    @ExceptionHandler(PostLikeUnavailableException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public PostErrorResponseVo likeUnavailable(PostLikeUnavailableException postLikeUnavailableException) {
        return new PostErrorResponseVo(503, "SERVICE_UNAVAILABLE", postLikeUnavailableException.getMessage());
    }

    @ExceptionHandler(PostUpdateForbiddenException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public PostErrorResponseVo updateForbidden(PostUpdateForbiddenException postUpdateForbiddenException) {
        return new PostErrorResponseVo(403, "FORBIDDEN", postUpdateForbiddenException.getMessage());
    }

    @ExceptionHandler({PostNotFoundException.class, PostTargetNotFoundException.class})
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public PostErrorResponseVo notFound(RuntimeException runtimeException) {
        return new PostErrorResponseVo(404, "NOT_FOUND", runtimeException.getMessage());
    }

    @ExceptionHandler(PostImageLinkException.class)
    @ResponseStatus(HttpStatus.BAD_GATEWAY)
    public PostErrorResponseVo imageLinkFailed(PostImageLinkException postImageLinkException) {
        return new PostErrorResponseVo(502, "IMAGE_LINK_FAILED", postImageLinkException.getMessage());
    }

    @ExceptionHandler(InvalidPostFilterException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public PostErrorResponseVo invalidFilter(InvalidPostFilterException invalidPostFilterException) {
        return new PostErrorResponseVo(400, "INVALID_FILTER", invalidPostFilterException.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public PostErrorResponseVo invalidPost(IllegalArgumentException illegalArgumentException) {
        return new PostErrorResponseVo(400, "VALIDATION_ERROR", illegalArgumentException.getMessage());
    }

    @ExceptionHandler({MissingServletRequestParameterException.class, MethodArgumentTypeMismatchException.class,
            HandlerMethodValidationException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public PostErrorResponseVo invalidParameter() {
        return new PostErrorResponseVo(400, "VALIDATION_ERROR", "요청 헤더와 파라미터 값을 확인해 주세요.");
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public PostErrorResponseVo invalidBody() {
        return new PostErrorResponseVo(400, "VALIDATION_ERROR", "요청 본문과 필드 값을 확인해 주세요.");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public PostErrorResponseVo invalidRequest(MethodArgumentNotValidException methodArgumentNotValidException) {
        FieldError fieldError = methodArgumentNotValidException.getBindingResult().getFieldErrors().get(0);
        if ("page".equals(fieldError.getField()) || "size".equals(fieldError.getField())) {
            return new PostErrorResponseVo(400, "INVALID_FILTER", "page와 size는 정수여야 합니다.");
        }
        return new PostErrorResponseVo(400, "VALIDATION_ERROR", fieldError.getField() + " " + fieldError.getDefaultMessage());
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<PostErrorResponseVo> missingHeader(MissingRequestHeaderException missingRequestHeaderException) {
        if ("X-Account-Id".equalsIgnoreCase(missingRequestHeaderException.getHeaderName())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new PostErrorResponseVo(401, "UNAUTHORIZED", "X-Account-Id 헤더가 필요합니다."));
        }
        return ResponseEntity.badRequest().body(new PostErrorResponseVo(400, "VALIDATION_ERROR",
                missingRequestHeaderException.getHeaderName() + " 헤더가 필요합니다."));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<PostErrorResponseVo> authenticationFailed(ResponseStatusException responseStatusException) {
        return ResponseEntity.status(responseStatusException.getStatusCode())
                .body(new PostErrorResponseVo(responseStatusException.getStatusCode().value(), "UNAUTHORIZED", responseStatusException.getReason()));
    }
}
