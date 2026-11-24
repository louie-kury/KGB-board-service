package com.louiekury.board.post.application.createpost;

import com.louiekury.board.post.application.model.AuthorResult;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@Builder(access = AccessLevel.PRIVATE)
public class CreatePostCommand {

    private final AuthorResult author;
    private final String key;
    private final String boardId;
    private final String categoryId;
    private final String title;
    private final String content;
    private final List<String> mediaIds;

    public static CreatePostCommand of(AuthorResult author, String key, String boardId, String categoryId,
                                       String title, String content, List<String> mediaIds) {
        return CreatePostCommand.builder()
            .author(author)
            .key(key)
            .boardId(boardId)
            .categoryId(categoryId)
            .title(title)
            .content(content)
            .mediaIds(mediaIds == null ? List.of() : Collections.unmodifiableList(new ArrayList<>(mediaIds)))
            .build();
    }
}
