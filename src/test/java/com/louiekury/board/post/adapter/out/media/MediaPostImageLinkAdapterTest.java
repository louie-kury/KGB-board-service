package com.louiekury.board.post.adapter.out.media;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.louiekury.board.post.domain.exception.PostImageLinkException;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class MediaPostImageLinkAdapterTest {

    @Test
    void sendsBoardTokenAndAttachment() throws Exception {
        AtomicReference<String> token = new AtomicReference<>();
        AtomicReference<String> body = new AtomicReference<>();
        AtomicReference<String> method = new AtomicReference<>();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/internal/posts/", exchange -> {
            token.set(exchange.getRequestHeaders().getFirst("X-Internal-Token"));
            method.set(exchange.getRequestMethod());
            body.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
        });
        server.start();
        try {
            UUID postId = UUID.fromString("11111111-1111-4111-8111-111111111111");
            UUID mediaId = UUID.fromString("22222222-2222-4222-8222-222222222222");
            UUID uploaderId = UUID.fromString("33333333-3333-4333-8333-333333333333");
            String secret = "0123456789abcdef0123456789abcdef";
            new MediaPostImageLinkAdapter("http://127.0.0.1:" + server.getAddress().getPort(), secret)
                    .link(postId, mediaId, uploaderId);

            assertThat(body.get()).isEqualTo("{\"mediaId\":\"" + mediaId + "\",\"uploaderId\":\"" + uploaderId + "\"}");
            String[] parts = token.get().split("\\.");
            String payload = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
            assertThat(payload).contains("\"sub\":\"board-service\"");
            assertThat(payload).contains("\"scope\":\"post-attachments:link\"");
            assertThat(payload).doesNotContain("accountId");
            MediaPostImageLinkAdapter mediaPostImageLinkAdapter = new MediaPostImageLinkAdapter(
                    "http://127.0.0.1:" + server.getAddress().getPort(), secret);
            mediaPostImageLinkAdapter.replace(postId, List.of(mediaId), uploaderId);
            assertThat(method.get()).isEqualTo("PUT");
            assertThat(body.get()).isEqualTo("{\"uploaderId\":\"" + uploaderId + "\",\"mediaIds\":[\"" + mediaId + "\"]}");
            mediaPostImageLinkAdapter.replace(postId, List.of(), uploaderId);
            assertThat(body.get()).endsWith("\"mediaIds\":[]}");
        } finally {
            server.stop(0);
        }
    }

    @Test
    void rejectsAMissingSecret() {
        assertThatThrownBy(() -> new MediaPostImageLinkAdapter("http://127.0.0.1:9", "")
                .link(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID()))
                .isInstanceOf(PostImageLinkException.class);
    }
}
