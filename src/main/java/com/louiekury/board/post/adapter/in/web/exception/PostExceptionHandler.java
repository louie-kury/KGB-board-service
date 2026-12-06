package com.louiekury.board.post.adapter.in.web.exception;

import com.louiekury.board.common.response.BaseResponseEntity;
import com.louiekury.board.post.adapter.in.web.PostController;
import com.louiekury.board.post.domain.exception.PostNotFoundException;
import com.louiekury.board.post.domain.exception.PostTargetNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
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

    @ExceptionHandler({PostNotFoundException.class, PostTargetNotFoundException.class})
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public BaseResponseEntity<Void> notFound(RuntimeException exception) {
        return new BaseResponseEntity<>(404, exception.getMessage(), null);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public BaseResponseEntity<Void> invalidPost(IllegalArgumentException exception) {
        return new BaseResponseEntity<>(400, exception.getMessage(), null);
    }

    @ExceptionHandler({MissingServletRequestParameterException.class, MethodArgumentTypeMismatchException.class,
            HandlerMethodValidationException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public BaseResponseEntity<Void> invalidParameter() {
        return new BaseResponseEntity<>(400, "조회 조건과 페이지 값을 확인해 주세요.", null);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public BaseResponseEntity<Void> invalidBody() {
        return new BaseResponseEntity<>(400, "요청 본문과 필드 값을 확인해 주세요.", null);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public BaseResponseEntity<Void> invalidRequest(MethodArgumentNotValidException exception) {
        var error = exception.getBindingResult().getFieldErrors().get(0);
        return new BaseResponseEntity<>(400, error.getField() + " " + error.getDefaultMessage(), null);
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public BaseResponseEntity<Void> missingAccountHeader() {
        return new BaseResponseEntity<>(401, "X-Account-Id 헤더가 필요합니다.", null);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<BaseResponseEntity<Void>> authenticationFailed(ResponseStatusException exception) {
        return ResponseEntity.status(exception.getStatusCode())
                .body(new BaseResponseEntity<>(exception.getStatusCode().value(), exception.getReason(), null));
    }
}
