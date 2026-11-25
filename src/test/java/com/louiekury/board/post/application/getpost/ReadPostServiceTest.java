package com.louiekury.board.post.application.getpost;

import com.louiekury.board.post.application.port.out.ReadPostPort;
import com.louiekury.board.shared.exception.BusinessException;
import com.louiekury.board.shared.exception.ErrorCode;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReadPostServiceTest {
    private final ReadPostPort port = mock(ReadPostPort.class);
    private final ReadPostService service = new ReadPostService(port);

    @Test
    void invalidFiltersAreRejectedBeforeReading() {
        assertInvalid(null, null, 0, 20);
        assertInvalid(" ", null, 0, 20);
        assertInvalid("board", "", 0, 20);
        assertInvalid("board", null, -1, 20);
        assertInvalid("board", null, 0, 0);
        assertInvalid("board", null, 0, 101);
        verifyNoInteractions(port);
    }

    private void assertInvalid(String board, String category, int page, int size) {
        var error = assertThrows(BusinessException.class, () -> service.list(board, category, page, size, null));
        assertEquals(ErrorCode.INVALID_FILTER, error.getErrorCode());
    }

    @Test
    void acceptsLastSupportedPageSizeAndAnonymousDetail() {
        service.list("board", null, 0, 100, null);
        service.detail("post", null);
        verify(port).list("board", null, 0, 100, null);
        verify(port).detail("post", null);
    }
}
