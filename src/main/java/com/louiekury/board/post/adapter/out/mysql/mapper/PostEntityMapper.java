package com.louiekury.board.post.adapter.out.mysql.mapper;

import com.louiekury.board.post.adapter.out.mysql.entity.PostCreationSnapshot;
import com.louiekury.board.post.adapter.out.mysql.entity.PostEntity;
import com.louiekury.board.post.domain.model.PostDomain;
import org.springframework.stereotype.Component;

@Component
public class PostEntityMapper {

    public PostEntity toPost(PostDomain postDomain, String boardUuid, String categoryUuid,
                             PostCreationSnapshot postCreationSnapshot) {
        return new PostEntity(postDomain.getPostUuid(), boardUuid, categoryUuid,
                postDomain.getAuthorUuid(), postDomain.getTitle(), postDomain.getContent(),
                postDomain.getCreatedAt().toLocalDateTime(), postCreationSnapshot);
    }
}
