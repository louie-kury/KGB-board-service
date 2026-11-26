package com.louiekury.board.post.application.updatepost;

import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class UpdatePostCommand {
    private final boolean valid;
    private final boolean empty;
    private final String title;
    private final String content;
    private final List<String> mediaIds;

    public static UpdatePostCommand of(boolean valid, boolean empty, String title, String content, List<String> mediaIds) {
        return new UpdatePostCommand(valid, empty, title, content, List.copyOf(mediaIds));
    }
}
