package com.louiekury.board.post.application.getpost;

import com.louiekury.board.post.application.model.AuthorResult;
import java.util.Map;

public interface ReadPostUseCase {
    Map<String, Object> list(String board, String category, int page, int size, AuthorResult viewer);
    Map<String, Object> detail(String id, AuthorResult viewer);
}
