package com.louiekury.board.post.application.getpost;

import com.louiekury.board.post.application.model.AuthorResult;
import com.louiekury.board.post.application.port.out.ReadPostPort;
import com.louiekury.board.shared.exception.BusinessException;
import com.louiekury.board.shared.exception.ErrorCode;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
class ReadPostService implements ReadPostUseCase {
    private final ReadPostPort posts;

    @Override
    public Map<String, Object> list(String board, String category, int page, int size, AuthorResult viewer) {
        if (board == null || board.isBlank() || (category != null && category.isBlank())
                || page < 0 || size < 1 || size > 100) {
            throw new BusinessException(ErrorCode.INVALID_FILTER);
        }
        return posts.list(board, category, page, size, viewer);
    }

    @Override
    public Map<String, Object> detail(String id, AuthorResult viewer) {
        return posts.detail(id, viewer);
    }
}
