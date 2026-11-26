package com.louiekury.board.global.web.response;

import com.louiekury.board.post.application.model.MediaReference;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@Builder(access = AccessLevel.PRIVATE)
public class MediaResponseDto {
    private final String mediaId;
    private final String fileName;
    private final String contentType;
    private final long fileSize;
    private final String fileUrl;

    public static MediaResponseDto from(MediaReference result) {
        if (result == null) {
            return null;
        }
        return MediaResponseDto.builder()
            .mediaId(result.getMediaId())
            .fileName(result.getFileName())
            .contentType(result.getContentType())
            .fileSize(result.getFileSize())
            .fileUrl(result.getFileUrl())
            .build();
    }
}
