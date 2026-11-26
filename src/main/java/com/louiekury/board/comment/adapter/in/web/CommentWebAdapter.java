package com.louiekury.board.comment.adapter.in.web;

import com.louiekury.board.comment.adapter.in.web.dto.request.CreateCommentRequestDto;
import com.louiekury.board.comment.adapter.in.web.dto.request.UpdateCommentRequestDto;
import com.louiekury.board.comment.adapter.in.web.dto.response.CommentPageResponseDto;
import com.louiekury.board.comment.adapter.in.web.dto.response.CommentResponseDto;
import com.louiekury.board.comment.application.createcomment.CreateCommentUseCase;
import com.louiekury.board.comment.application.deletecomment.DeleteCommentUseCase;
import com.louiekury.board.comment.application.getcomments.GetCommentsUseCase;
import com.louiekury.board.comment.application.updatecomment.UpdateCommentUseCase;
import com.louiekury.board.global.web.response.ApiResponse;
import com.louiekury.board.post.application.model.AuthorResult;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CommentWebAdapter {
    private final DeleteCommentUseCase deleteCommentUseCase;
    private final UpdateCommentUseCase updateCommentUseCase;
    private final GetCommentsUseCase getCommentsUseCase;
    private final CreateCommentUseCase createCommentUseCase;

    public ApiResponse<CommentResponseDto> createComment(String postId, CreateCommentRequestDto request,
            String key,
            AuthorResult author) {
        return ApiResponse.success(CommentResponseDto.from(createCommentUseCase.createComment(postId, request.getParentCommentId(), request.getContent(), key, author)));
    }

    public ApiResponse<CommentPageResponseDto> getComments(String postId, int page,
            int size, AuthorResult viewer) {
        return ApiResponse.success(CommentPageResponseDto.from(getCommentsUseCase.getComments(postId, null, page, size, viewer)));
    }

    public ApiResponse<CommentPageResponseDto> getReplies(String id, int page,
            int size, AuthorResult viewer) {
        return ApiResponse.success(CommentPageResponseDto.from(getCommentsUseCase.getComments(null, id, page, size, viewer)));
    }

    public ApiResponse<CommentResponseDto> updateComment(String id, UpdateCommentRequestDto request,
            AuthorResult author) {
        return ApiResponse.success(CommentResponseDto.from(updateCommentUseCase.updateComment(id, request.getContent(), author)));
    }

    public ResponseEntity<Void> deleteComment(String id, AuthorResult author) {
        deleteCommentUseCase.deleteComment(id, author);
        return ResponseEntity.noContent().build();
    }
}
