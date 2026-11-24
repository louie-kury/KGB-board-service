package com.louiekury.board.post.application.port.out;

import java.util.List;

public interface CreatePostMediaPort {

    void createPostAttachments(String authorization, List<String> mediaIds);
}
