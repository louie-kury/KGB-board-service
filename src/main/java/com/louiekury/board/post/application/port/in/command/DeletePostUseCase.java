package com.louiekury.board.post.application.port.in.command;

public interface DeletePostUseCase {

    void deletePost(String postUuid, String authorUuid);
}
