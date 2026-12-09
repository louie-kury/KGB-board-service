package com.louiekury.board.post.application.port.out;

import java.util.UUID;

public interface PostImageLinkPort {

    void link(UUID postId, UUID mediaId, UUID uploaderId);
}
