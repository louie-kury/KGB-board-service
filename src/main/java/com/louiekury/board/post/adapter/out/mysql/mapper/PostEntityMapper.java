package com.louiekury.board.post.adapter.out.mysql.mapper;

import com.louiekury.board.post.adapter.out.mysql.entity.PostEntity;
import com.louiekury.board.post.domain.model.PostDomain;
import org.springframework.stereotype.Component;

@Component
public class PostEntityMapper {

    public PostEntity toPost(PostDomain post, String boardUuid, String categoryUuid) {
        return new PostEntity(post.getUuid(), boardUuid, categoryUuid,
                post.getAuthorUuid(), post.getTitle(), post.getContent(), post.getCreatedAt().toLocalDateTime());
    }
}
