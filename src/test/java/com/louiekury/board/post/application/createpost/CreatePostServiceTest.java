package com.louiekury.board.post.application.createpost;

import com.louiekury.board.post.application.model.AuthorResult;
import com.louiekury.board.post.application.model.CategoryResult;
import com.louiekury.board.post.application.model.PostResult;
import com.louiekury.board.post.application.port.out.CreatePostMediaPort;
import com.louiekury.board.post.application.port.out.CreatePostPort;
import com.louiekury.board.shared.exception.BusinessException;
import com.louiekury.board.shared.exception.ErrorCode;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CreatePostServiceTest {

    private final CreatePostPort posts = mock(CreatePostPort.class);
    private final CreatePostMediaPort media = mock(CreatePostMediaPort.class);
    private final CreatePostUseCase useCase = new CreatePostService(posts, media, new CreatePostTransaction(posts));
    private final AuthorResult author = AuthorResult.of("member", "집사", null);

    @Test
    @DisplayName("첨부가 없는 회원의 글을 생성하고 발급된 글 ID와 내용을 반환한다")
    void createsPostWithoutMedia() {
        CreatePostCommand command = command("제목", "내용", List.of());
        PostResult saved = savedPost();
        when(posts.getPreviousPostForUpdate(command)).thenReturn(Optional.empty());
        when(posts.createPost(command)).thenReturn(saved);

        PostResult result = useCase.createPost(command, "Bearer test");

        assertEquals("post-id", result.getPostId());
        assertEquals("내용", result.getContent());
        assertEquals("member", result.getAuthor().getMemberId());
        verifyNoInteractions(media);
    }

    @Test
    @DisplayName("재시도 요청은 기존 글을 반환하고 글과 첨부를 다시 저장하지 않는다")
    void replaysExistingCreation() {
        CreatePostCommand command = command("제목", "내용", List.of("media-id"));
        when(posts.getPreviousPost(command)).thenReturn(Optional.of(savedPost()));

        PostResult result = useCase.createPost(command, "Bearer test");

        assertEquals("post-id", result.getPostId());
        verify(posts, never()).createPost(command);
        verifyNoInteractions(media);
    }

    @Test
    @DisplayName("DB 열 한도를 넘는 제목과 본문은 검증 오류로 거절한다")
    void rejectsOversizedTextBeforeSaving() {
        List<CreatePostCommand> invalid = List.of(
            command("가".repeat(201), "내용", List.of()),
            command("제목", "가".repeat(21846), List.of())
        );
        for (CreatePostCommand command : invalid) {
            BusinessException error = assertThrows(BusinessException.class,
                () -> useCase.createPost(command, "Bearer test"));
            assertEquals(ErrorCode.VALIDATION_ERROR, error.getErrorCode());
        }
        verifyNoInteractions(posts, media);
    }

    private PostResult savedPost() {
        return PostResult.of("post-id", "board", CategoryResult.of("category", "건강"),
            "제목", "내용", author, OffsetDateTime.parse("2026-11-24T09:00:00+09:00"));
    }

    private CreatePostCommand command(String title, String content, List<String> mediaIds) {
        return CreatePostCommand.of(author, "retry-key", "board", "category", title, content, mediaIds);
    }
}
