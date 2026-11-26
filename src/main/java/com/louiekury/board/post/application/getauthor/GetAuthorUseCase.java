package com.louiekury.board.post.application.getauthor;

import com.louiekury.board.post.application.model.AuthorResult;

public interface GetAuthorUseCase {

    AuthorResult getAuthor(String authorization);
}
