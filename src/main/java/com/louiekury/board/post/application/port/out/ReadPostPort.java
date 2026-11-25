package com.louiekury.board.post.application.port.out;

import com.louiekury.board.post.application.model.AuthorResult;
import java.util.Map;

public interface ReadPostPort {
    Map<String, Object> list(String board, String category, int page, int size, AuthorResult viewer);
    Map<String, Object> detail(String id, AuthorResult viewer);
}
