package com.louiekury.board.post.adapter.out.persistence;

import com.louiekury.board.post.application.createpost.CreatePostCommand;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

final class RequestDigest {

    private RequestDigest() {
    }

    static String key(String key) {
        return HexFormat.of().formatHex(newDigest().digest(key.getBytes(StandardCharsets.UTF_8)));
    }

    static String payload(CreatePostCommand command) {
        MessageDigest digest = newDigest();
        append(digest, command.getBoardId());
        append(digest, command.getCategoryId());
        append(digest, command.getTitle());
        append(digest, command.getContent());
        command.getMediaIds().forEach(id -> append(digest, id));
        return HexFormat.of().formatHex(digest.digest());
    }

    private static void append(MessageDigest digest, String text) {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        digest.update(ByteBuffer.allocate(Integer.BYTES).putInt(bytes.length).array());
        digest.update(bytes);
    }

    private static MessageDigest newDigest() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
