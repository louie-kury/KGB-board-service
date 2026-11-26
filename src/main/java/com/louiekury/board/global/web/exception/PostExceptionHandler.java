package com.louiekury.board.global.web.exception;

import com.louiekury.board.global.web.response.ApiResponse;
import com.louiekury.board.post.adapter.in.web.PostController;
import com.louiekury.board.shared.exception.BusinessException;
import com.louiekury.board.shared.exception.ErrorCode;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = {PostController.class, com.louiekury.board.comment.adapter.in.web.CommentController.class, com.louiekury.board.reaction.adapter.in.web.ReactionController.class})
public class PostExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Void>> handleBusinessException(BusinessException exception) {
        ErrorCode code = exception.getErrorCode();
        HttpStatus status = switch (code) {
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case INVALID_PARENT, EMPTY_UPDATE, INVALID_FILTER, VALIDATION_ERROR -> HttpStatus.BAD_REQUEST;
            case UNAUTHORIZED -> HttpStatus.UNAUTHORIZED;
            case FORBIDDEN, ACCOUNT_UNAVAILABLE -> HttpStatus.FORBIDDEN;
            case COMMENT_HAS_REPLIES, COMMENT_DEPTH_EXCEEDED, IDEMPOTENCY_CONFLICT, MEDIA_NOT_READY -> HttpStatus.CONFLICT;
            case ATTACHMENT_LIMIT_EXCEEDED -> HttpStatus.UNPROCESSABLE_CONTENT;
            case REACTION_UNAVAILABLE, MEDIA_UNAVAILABLE, IDENTITY_UNAVAILABLE -> HttpStatus.SERVICE_UNAVAILABLE;
        };
        return ResponseEntity.status(status).body(ApiResponse.error(code.name(), code.getMessage()));
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class})
    public ResponseEntity<ApiResponse<Void>> handleValidation() {
        ErrorCode code = ErrorCode.VALIDATION_ERROR;
        return ResponseEntity.badRequest().body(ApiResponse.error(code.name(), code.getMessage()));
    }
}
