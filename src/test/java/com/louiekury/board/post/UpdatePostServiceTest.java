package com.louiekury.board.post;

import com.louiekury.board.post.application.port.in.dto.UpdatePostRequestDto;
import com.louiekury.board.post.application.port.out.PostImageLinkPort;
import com.louiekury.board.post.application.port.out.PostRepositoryPort;
import com.louiekury.board.post.application.service.command.UpdatePostService;
import com.louiekury.board.post.domain.exception.PostImageLinkException;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class UpdatePostServiceTest {
    @Test
    void disabledReplacementRejectsPhotoChangesBeforeSavingButAllowsTextEdits() {
        PostRepositoryPort postRepositoryPort = mock(PostRepositoryPort.class);
        PostImageLinkPort postImageLinkPort = mock(PostImageLinkPort.class);
        UpdatePostService updatePostService = new UpdatePostService(postRepositoryPort, postImageLinkPort, false);
        UpdatePostRequestDto photoUpdatePostRequestDto = new UpdatePostRequestDto("제목", null, List.of());
        assertThrows(PostImageLinkException.class,
                () -> updatePostService.updatePost("post", photoUpdatePostRequestDto, "author"));
        verifyNoInteractions(postRepositoryPort, postImageLinkPort);

        UpdatePostRequestDto textUpdatePostRequestDto = new UpdatePostRequestDto("제목", null, null);
        updatePostService.updatePost("post", textUpdatePostRequestDto, "author");
        verify(postRepositoryPort).update("post", "author", textUpdatePostRequestDto);
        verifyNoInteractions(postImageLinkPort);
    }
}
