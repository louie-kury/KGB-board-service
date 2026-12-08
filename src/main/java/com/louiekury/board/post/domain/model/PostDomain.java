package com.louiekury.board.post.domain.model;

import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class PostDomain {

    public static final ZoneId TIME_ZONE = ZoneId.of("Asia/Seoul");

    private final String postUuid;
    private final String boardUuid;
    private final String categoryUuid;
    private final String authorUuid;
    private final String title;
    private final String content;
    private final OffsetDateTime createdAt;

    public static PostDomain create(UUID idempotencyKey, String boardUuid, String categoryUuid, String authorUuid,
                                    String title, String content) {
        validateTitle(title);
        validateContent(content);
        // 한 작성자의 재시도는 같은 게시글 UUID의 유일 제약으로 직렬화한다.
        String postUuidSeed = authorUuid + ":" + idempotencyKey;
        String postUuid = UUID.nameUUIDFromBytes(postUuidSeed.getBytes(StandardCharsets.UTF_8)).toString();
        return new PostDomain(postUuid, boardUuid, categoryUuid, authorUuid, title, content, now());
    }

    public static void validateUpdate(String title, String content) {
        if (title == null && content == null) {
            throw new IllegalArgumentException("수정할 제목이나 본문을 입력해 주세요.");
        }
        if (title != null) {
            validateTitle(title);
        }
        if (content != null) {
            validateContent(content);
        }
    }

    private static void validateTitle(String title) {
        if (title == null || title.isBlank() || title.codePointCount(0, title.length()) > 200) {
            throw new IllegalArgumentException("게시글 제목은 공백이 아닌 1~200자여야 합니다.");
        }
    }

    private static void validateContent(String content) {
        if (content == null || content.isBlank() || content.getBytes(StandardCharsets.UTF_8).length > 65_535) {
            throw new IllegalArgumentException("게시글 본문은 필수이며 UTF-8 기준 65,535바이트까지 저장할 수 있습니다.");
        }
    }

    public static OffsetDateTime now() {
        return OffsetDateTime.now(TIME_ZONE).truncatedTo(ChronoUnit.SECONDS);
    }
}
