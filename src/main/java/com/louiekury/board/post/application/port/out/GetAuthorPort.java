package com.louiekury.board.post.application.port.out;

import com.louiekury.board.post.application.model.AuthorResult;

public interface GetAuthorPort {

    AuthorResult getAuthor(String authorization);
}
