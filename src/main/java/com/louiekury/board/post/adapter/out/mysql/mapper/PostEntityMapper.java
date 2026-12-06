package com.louiekury.board.post.adapter.out.mysql.mapper;

import com.louiekury.board.post.adapter.out.mysql.entity.PostEntity;
import com.louiekury.board.post.domain.model.PostDomain;
import org.springframework.stereotype.Component;

@Component
public class PostEntityMapper {

    public PostEntity toPost(PostDomain post, String boardUuid) {
        return new PostEntity(post.getUuid(), boardUuid,
                post.getAuthorUuid(), post.getTitle(), post.getContent(), post.getCreatedAt().toLocalDateTime());
    }
}
