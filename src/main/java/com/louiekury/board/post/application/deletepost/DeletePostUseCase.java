package com.louiekury.board.post.application.deletepost;

import com.louiekury.board.post.application.model.AuthorResult;

public interface DeletePostUseCase {

    void deletePost(String id, AuthorResult author);
}
