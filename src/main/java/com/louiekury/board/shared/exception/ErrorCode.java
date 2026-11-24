package com.louiekury.board.shared.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {
    REACTION_UNAVAILABLE("좋아요 요청 접수를 확인할 수 없습니다."),
    INVALID_PARENT("같은 게시글의 유효한 부모 댓글을 지정하세요."),
    COMMENT_HAS_REPLIES("답글이 있는 댓글은 수정할 수 없습니다."),
    COMMENT_DEPTH_EXCEEDED("댓글 깊이는 4단계까지 허용됩니다."),
    EMPTY_UPDATE("수정할 항목이 없습니다."),
    INVALID_FILTER("조회 조건이 올바르지 않습니다."),
    NOT_FOUND("게시글 또는 조회 대상을 찾을 수 없습니다."),
    FORBIDDEN("작성자만 변경할 수 있습니다."),
    VALIDATION_ERROR("요청 값이 올바르지 않습니다."),
    UNAUTHORIZED("로그인이 필요합니다."),
    ACCOUNT_UNAVAILABLE("사용할 수 없는 계정입니다."),
    IDEMPOTENCY_CONFLICT("같은 키로 이미 다른 작성 요청을 처리했습니다."),
    ATTACHMENT_LIMIT_EXCEEDED("첨부 가능한 파일 개수를 초과했습니다."),
    MEDIA_NOT_READY("게시글에 첨부할 수 없는 파일입니다."),
    MEDIA_UNAVAILABLE("미디어 연결을 처리할 수 없습니다."),
    IDENTITY_UNAVAILABLE("회원 인증 정보를 확인할 수 없습니다.");

    private final String message;
}
