package com.louiekury.board.post;

import com.louiekury.board.board.adapter.out.mysql.entity.BoardEntity;
import com.louiekury.board.post.adapter.out.mysql.entity.PostEntity;
import com.sun.net.httpserver.HttpServer;
import jakarta.persistence.EntityManager;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {"eureka.client.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:attach_post;MODE=MySQL",
        "media.internal-token-secret=0123456789abcdef0123456789abcdef"})
@AutoConfigureMockMvc
@Transactional
class AttachPostImageIntegrationTest {
    private static HttpServer server;
    private static final AtomicInteger links = new AtomicInteger();
    private static final AtomicInteger reads = new AtomicInteger();
    private static String data;
    private static String requestBody;

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private EntityManager entityManager;

    @DynamicPropertySource
    static void media(DynamicPropertyRegistry registry) throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/media/attachments", exchange -> {
            reads.incrementAndGet();
            byte[] result = ("{\"data\":" + data + "}").getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, result.length);
            exchange.getResponseBody().write(result);
            exchange.close();
        });
        server.createContext("/api/internal/posts/", exchange -> {
            links.incrementAndGet();
            requestBody = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
        });
        server.start();
        registry.add("media.service-url", () -> "http://127.0.0.1:" + server.getAddress().getPort());
    }

    @AfterAll
    static void stop() {
        server.stop(0);
    }

    private MockHttpServletRequestBuilder request(String postUuid, String mediaId) {
        return post("/api/posts/{id}/attachments", postUuid).contentType(MediaType.APPLICATION_JSON)
                .content("{\"mediaId\":\"" + mediaId + "\"}");
    }

    @Test
    void onlyOwnerCanLinkOnceAndExistingLinksArePreserved() throws Exception {
        String boardUuid = UUID.randomUUID().toString();
        String authorUuid = UUID.randomUUID().toString();
        String postUuid = UUID.randomUUID().toString();
        String mediaId = UUID.randomUUID().toString();
        entityManager.persist(new BoardEntity(boardUuid, "photos"));
        entityManager.persist(new PostEntity(postUuid, boardUuid, null, authorUuid, "제목", "본문", LocalDateTime.now()));
        entityManager.flush();
        data = "[]";
        mockMvc.perform(request(postUuid, mediaId)).andExpect(status().isUnauthorized());
        mockMvc.perform(request(postUuid, mediaId).header("X-Account-Id", UUID.randomUUID().toString()))
                .andExpect(status().isNotFound());
        mockMvc.perform(request(postUuid, "invalid").header("X-Account-Id", authorUuid))
                .andExpect(status().isBadRequest());
        assertEquals(0, reads.get());

        mockMvc.perform(request(postUuid, mediaId).header("X-Account-Id", authorUuid))
                .andExpect(status().isNoContent());
        assertEquals("{\"mediaId\":\"" + mediaId + "\",\"uploaderId\":\"" + authorUuid + "\"}", requestBody);
        String row = "{\"targetUuid\":\"" + postUuid + "\",\"mediaId\":\"%s\"}";
        data = "[" + row.formatted(mediaId) + "]";
        mockMvc.perform(request(postUuid, mediaId).header("X-Account-Id", authorUuid))
                .andExpect(status().isNoContent());
        StringBuilder items = new StringBuilder("[").append(row.formatted(mediaId));
        for (int index = 1; index < 5; index++) {
            items.append(",").append(row.formatted(UUID.randomUUID()));
        }
        data = items.append("]").toString();
        mockMvc.perform(request(postUuid, UUID.randomUUID().toString()).header("X-Account-Id", authorUuid))
                .andExpect(status().isBadRequest());
        data = "null";
        mockMvc.perform(request(postUuid, mediaId).header("X-Account-Id", authorUuid))
                .andExpect(status().isBadGateway());
        assertEquals(1, links.get());
    }
}
