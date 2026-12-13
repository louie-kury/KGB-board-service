package com.louiekury.board.post.application.port.out;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface PostImageLinkPort {

    Set<UUID> findLinkedMediaIds(UUID postId);

    void link(UUID postId, UUID mediaId, UUID uploaderId);

    void replace(UUID postId, List<UUID> mediaIds, UUID uploaderId);
}
