package com.louiekury.board.post.application.port.in.command;

public interface DeletePostUseCase {

    void deletePost(String postId, String authorUuid);
}
