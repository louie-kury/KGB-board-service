package com.louiekury.board.post.application.getpost;

import com.louiekury.board.post.application.model.AuthorResult;
import com.louiekury.board.post.application.model.PostDetailResult;
import com.louiekury.board.post.application.port.out.ManagePostPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetPostService implements GetPostUseCase {
    private final ManagePostPort posts;

    @Override
    @Transactional
    public PostDetailResult getPost(String id, AuthorResult viewer) {
        // 상세 집계를 먼저 끝내 카운터 잠금 시간을 줄인다. 응답에는 이번 요청이 증가시킨 값을 사용한다.
        PostDetailResult detail = posts.getPost(id, viewer);
        long count = posts.countView(id);
        return new PostDetailResult(detail.getPost().withViewCount(count), detail.getContent());
    }

    @Override
    @Transactional(readOnly = true)
    public PostDetailResult peekPost(String id, AuthorResult viewer) {
        return posts.getPost(id, viewer);
    }
}
