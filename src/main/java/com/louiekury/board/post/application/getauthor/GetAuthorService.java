package com.louiekury.board.post.application.getauthor;

import com.louiekury.board.post.application.model.AuthorResult;
import com.louiekury.board.post.application.port.out.GetAuthorPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class GetAuthorService implements GetAuthorUseCase {
    private final GetAuthorPort authors;

    @Override
    public AuthorResult getAuthor(String authorization) {
        return authors.getAuthor(authorization);
    }
}
