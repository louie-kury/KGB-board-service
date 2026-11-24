package com.louiekury.board.post.application.model;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@Builder(access = AccessLevel.PRIVATE)
public class MediaReference {

    private final String mediaId;
    private final String fileName;
    private final String contentType;
    private final long fileSize;
    private final String fileUrl;

    public static MediaReference of(String mediaId, String fileName, String contentType, long fileSize, String fileUrl) {
        return MediaReference.builder()
            .mediaId(mediaId)
            .fileName(fileName)
            .contentType(contentType)
            .fileSize(fileSize)
            .fileUrl(fileUrl)
            .build();
    }
}
