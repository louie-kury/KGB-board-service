package com.louiekury.board.post.application.getposts;

import com.louiekury.board.post.application.model.AuthorResult;
import com.louiekury.board.post.application.port.out.ManagePostPort;
import com.louiekury.board.shared.exception.BusinessException;
import com.louiekury.board.shared.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetPostsService implements GetPostsUseCase {
    private final ManagePostPort posts;

    @Override
    @Transactional(readOnly = true)
    public PostPageResult getPosts(String board, String category, int page, int size, AuthorResult viewer) {
        if (board == null || board.isBlank() || (category != null && category.isBlank())
                || page < 0 || size < 1 || size > 100) {
            throw new BusinessException(ErrorCode.INVALID_FILTER);
        }
        return posts.getPosts(board, category, page, size, viewer);
    }
}
