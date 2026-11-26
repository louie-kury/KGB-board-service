package com.louiekury.board.global.persistence;

import com.louiekury.board.post.application.model.AuthorResult;
import com.louiekury.board.post.application.model.MediaReference;
import tools.jackson.databind.ObjectMapper;

public final class AuthorProfileSnapshot {
    private AuthorProfileSnapshot() {}

    public static AuthorResult read(ObjectMapper json, String profile, String memberId) {
        return profile == null ? AuthorResult.of(memberId, null, null)
            : json.readValue(profile, StoredAuthor.class).toResult();
    }

    private record StoredAuthor(String memberId, String nickname, StoredMedia profileMedia) {
        AuthorResult toResult() {
            return AuthorResult.of(memberId, nickname, profileMedia == null ? null : profileMedia.toResult());
        }
    }

    private record StoredMedia(String mediaId, String fileName, String contentType, long fileSize, String fileUrl) {
        MediaReference toResult() {
            return MediaReference.of(mediaId, fileName, contentType, fileSize, fileUrl);
        }
    }
}
