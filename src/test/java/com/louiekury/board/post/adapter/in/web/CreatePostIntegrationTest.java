package com.louiekury.board.post.adapter.in.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@EnabledIfEnvironmentVariable(named = "BOARD_TEST_MYSQL_URL", matches = ".+")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class CreatePostIntegrationTest {

    private static final String BOARD = "bd000000-0000-4000-8000-000000000001";
    private static final String CATEGORY = "ct000000-0000-4000-8000-000000000001";
    private static final String MEMBER = "a1000000-0000-4000-8000-000000000001";
    private static final String OTHER_MEMBER = "a1000000-0000-4000-8000-000000000002";
    private static final String READY_MEDIA = "ea000000-0000-4000-8000-000000000001";
    private static final String PENDING_MEDIA = "ea000000-0000-4000-8000-000000000002";
    private static final String BODY = "반갑습니다.";
    private static HttpServer dependencies;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private ObjectMapper json;

    @LocalServerPort
    private int port;

    private final HttpClient client = HttpClient.newHttpClient();

    @DynamicPropertySource
    static void configureTestDependencies(DynamicPropertyRegistry properties) throws IOException {
        dependencies = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        dependencies.createContext("/api/members/me", exchange -> {
            String authorization = exchange.getRequestHeaders().getFirst("Authorization");
            String member;
            if ("Bearer test-member".equals(authorization) || "Bearer policy-unavailable".equals(authorization)) {
                member = MEMBER;
            } else if ("Bearer other-member".equals(authorization)) {
                member = OTHER_MEMBER;
            } else {
                respond(exchange, 401, "{\"code\":\"UNAUTHORIZED\"}");
                return;
            }
            respond(exchange, 200, """
                {"data":{"memberId":"%s","nickname":"루이집사","profileMedia":null}}
                """.formatted(member));
        });
        dependencies.createContext("/api/media/policies", exchange -> {
            if ("Bearer policy-unavailable".equals(exchange.getRequestHeaders().getFirst("Authorization"))) {
                respond(exchange, 404, "{}");
                return;
            }
            respond(exchange, 200, """
                {"data":{"usage":"POST_ATTACHMENT","allowedContentTypes":["image/jpeg"],"maxFileSizeBytes":1000000,"maxAttachments":1}}
                """);
        });
        dependencies.createContext("/api/media/", exchange -> {
            String mediaId = exchange.getRequestURI().getPath().substring("/api/media/".length());
            String status = READY_MEDIA.equals(mediaId) ? "READY" : "PENDING";
            respond(exchange, 200, """
                {"data":{"mediaId":"%s","status":"%s","usage":"POST_ATTACHMENT","ownerId":"%s"}}
                """.formatted(mediaId, status, MEMBER));
        });
        dependencies.start();
        String baseUrl = "http://127.0.0.1:" + dependencies.getAddress().getPort();
        properties.add("board.identity.base-url", () -> baseUrl);
        properties.add("board.media.base-url", () -> baseUrl);
        properties.add("spring.datasource.url", () -> System.getenv("BOARD_TEST_MYSQL_URL"));
        properties.add("spring.datasource.username", () -> System.getenv("BOARD_TEST_MYSQL_USER"));
        properties.add("spring.datasource.password", () -> System.getenv().getOrDefault("BOARD_TEST_MYSQL_PASSWORD", ""));
        properties.add("spring.jpa.hibernate.ddl-auto", () -> "none");
    }

    @BeforeAll
    void seedReferenceData() {
        jdbc.sql("INSERT INTO board(uuid,name) VALUES (?,?) ON DUPLICATE KEY UPDATE uuid=uuid")
            .params(BOARD, "자유").update();
        jdbc.sql("INSERT INTO category(uuid,name) VALUES (?,?) ON DUPLICATE KEY UPDATE uuid=uuid")
            .params(CATEGORY, "건강").update();
    }

    @AfterAll
    static void closeDependencies() {
        if (dependencies != null) {
            dependencies.stop(0);
        }
    }

    @Test
    @DisplayName("인증하지 않은 작성 요청은 401을 반환하고 저장하지 않는다")
    void rejectsAnonymousRequest() throws Exception {
        String title = newTitle();
        HttpResponse<String> response = send(null, key(), payload(title, CATEGORY, List.of()));
        assertEquals(401, response.statusCode(), response.body());
        assertEquals(0, countPosts(title));
    }

    @Test
    @DisplayName("인증된 작성 요청은 공개 응답을 반환하고 올바른 행을 MySQL에 저장한다")
    void createsPost() throws Exception {
        String title = newTitle();
        HttpResponse<String> response = send("test-member", key(), payload(title, CATEGORY, List.of()));
        assertEquals(201, response.statusCode(), response.body());
        JsonNode data = json.readTree(response.body()).path("data");
        String postId = data.path("postId").asString();
        UUID.fromString(postId);
        assertEquals(BOARD, data.path("boardId").asString());
        assertEquals(CATEGORY, data.path("category").path("categoryId").asString());
        assertEquals("건강", data.path("category").path("name").asString());
        assertEquals(MEMBER, data.path("author").path("memberId").asString());
        assertEquals("루이집사", data.path("author").path("nickname").asString());
        assertTrue(data.path("author").path("profileMedia").isNull());
        assertEquals(title, data.path("title").asString());
        assertEquals(BODY, data.path("content").asString());
        assertTrue(data.path("media").isArray() && data.path("media").isEmpty());
        assertTrue(data.path("createdAt").isString());
        assertTrue(data.path("updatedAt").isNull());
        assertEquals(0, data.path("likeCount").asInt());
        assertEquals(0, data.path("commentCount").asInt());
        assertEquals(1, data.path("viewCount").asInt());
        assertFalse(data.path("likedByMe").asBoolean());

        int matching = jdbc.sql("""
            SELECT COUNT(*) FROM post p
            JOIN board b ON b.id=p.board_id JOIN category c ON c.id=p.category_id
            WHERE p.uuid=? AND b.uuid=? AND c.uuid=? AND p.author_uuid=?
              AND p.title=? AND p.content=? AND p.created_at IS NOT NULL AND p.deleted_at IS NULL
            """).params(postId, BOARD, CATEGORY, MEMBER, title, BODY).query(Integer.class).single();
        assertEquals(1, matching);
    }

    @Test
    @DisplayName("제목이 비거나 존재하지 않는 카테고리를 지정하면 400이고 저장되지 않는다")
    void rejectsInvalidInput() throws Exception {
        String title = newTitle();
        assertEquals(400, send("test-member", key(), payload(" ", CATEGORY, List.of())).statusCode());
        assertEquals(400, send("test-member", key(), payload(title, "missing", List.of())).statusCode());
        String nullMedia = payload(title, CATEGORY, List.of()).replace("[]", "[null]");
        assertEquals(400, send("test-member", key(), nullMedia).statusCode());
        assertEquals(0, countPosts(title));
    }

    @Test
    @DisplayName("동시 재시도는 한 행을 생성하고 같은 키에 다른 입력은 409를 반환한다")
    void handlesConcurrentRetries() throws Exception {
        String title = newTitle();
        String key = key();
        String body = payload(title, CATEGORY, List.of());
        HttpRequest request = request("test-member", key, body);
        var first = client.sendAsync(request, HttpResponse.BodyHandlers.ofString());
        var second = client.sendAsync(request, HttpResponse.BodyHandlers.ofString());
        CompletableFuture.allOf(first, second).join();
        assertEquals(201, first.join().statusCode(), first.join().body());
        assertEquals(201, second.join().statusCode(), second.join().body());
        assertEquals(json.readTree(first.join().body()), json.readTree(second.join().body()));
        assertEquals(1, countPosts(title));

        String changed = newTitle();
        HttpResponse<String> conflict = send("test-member", key, payload(changed, CATEGORY, List.of()));
        assertEquals(409, conflict.statusCode(), conflict.body());
        assertEquals(0, countPosts(changed));
        assertEquals(201, send("other-member", key, body).statusCode());
        assertEquals(2, countPosts(title));
    }

    @Test
    @DisplayName("미디어 준비 상태와 정책 개수를 검증하고 잘못된 첨부는 글을 저장하지 않는다")
    void rejectsInvalidMedia() throws Exception {
        String title = newTitle();
        HttpResponse<String> pending = send("test-member", key(), payload(title, CATEGORY, List.of(PENDING_MEDIA)));
        assertEquals(409, pending.statusCode(), pending.body());
        assertEquals("MEDIA_NOT_READY", json.readTree(pending.body()).path("code").asString());
        HttpResponse<String> excess = send("test-member", key(), payload(title, CATEGORY, List.of(READY_MEDIA, PENDING_MEDIA)));
        assertEquals(422, excess.statusCode(), excess.body());
        assertEquals("ATTACHMENT_LIMIT_EXCEEDED", json.readTree(excess.body()).path("code").asString());
        assertEquals(0, countPosts(title));
    }

    @Test
    @DisplayName("첨부 연결 서비스를 사용할 수 없으면 503을 반환하고 글이 남지 않는다")
    void rollsBackWhenReadyMediaCannotBeLinked() throws Exception {
        String title = newTitle();
        String key = key();
        String body = payload(title, CATEGORY, List.of(READY_MEDIA));
        HttpResponse<String> response = send("test-member", key, body);
        assertEquals(503, response.statusCode(), response.body());
        assertEquals(0, countPosts(title));
        assertEquals(503, send("test-member", key, body).statusCode());
        assertEquals(0, countPosts(title));
    }

    @Test
    @DisplayName("첨부 정책 엔드포인트 장애는 503이며 게시글을 저장하지 않는다")
    void returnsUnavailableForMissingMediaPolicy() throws Exception {
        String title = newTitle();
        HttpResponse<String> result = send("policy-unavailable", key(), payload(title, CATEGORY, List.of(READY_MEDIA)));
        assertEquals(503, result.statusCode(), result.body());
        assertEquals(0, countPosts(title));
    }

    @Test
    void publicReads() throws Exception {
        String title = newTitle();
        var created = send("test-member", key(), payload(title, CATEGORY, List.of()));
        assertEquals(201, created.statusCode(), created.body());
        String id = json.readTree(created.body()).path("data").path("postId").asString();
        var detail = call("GET", "/" + id, null, null);
        assertEquals(200, detail.statusCode(), detail.body());
        var data = json.readTree(detail.body()).path("data");
        assertEquals(title, data.path("title").asString());
        assertEquals("루이집사", data.path("author").path("nickname").asString());
        assertTrue(data.path("likedByMe").isNull());
        var list = call("GET", "?boardId=" + BOARD + "&categoryId=" + CATEGORY + "&size=1", null, null);
        assertEquals(200, list.statusCode(), list.body());
        var first = json.readTree(list.body()).path("data").path("content").get(0);
        assertEquals(id, first.path("postId").asString());
        assertFalse(first.has("content"));
        assertEquals(400, call("GET", "?boardId=" + BOARD + "&page=-1", null, null).statusCode());
        var invalidPage = call("GET", "?boardId=" + BOARD + "&page=abc", null, null);
        assertEquals(400, invalidPage.statusCode(), invalidPage.body());
        assertEquals("INVALID_FILTER", json.readTree(invalidPage.body()).path("code").asString());
    }

    private HttpResponse<String> call(String method, String suffix, String member, String body) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/posts" + suffix))
            .header("Content-Type", "application/json");
        if (member != null) {
            request.header("Authorization", "Bearer " + member);
        }
        return client.send(request.method(method, body == null ? HttpRequest.BodyPublishers.noBody()
            : HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
    }
    private static void respond(HttpExchange exchange, int status, String json) throws IOException {
        try (exchange) {
            byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
        }
    }

    private String newTitle() {
        return "게시글-" + UUID.randomUUID();
    }

    private String key() {
        return UUID.randomUUID().toString();
    }

    private String payload(String title, String category, List<String> media) {
        return json.createObjectNode().put("boardId", BOARD).put("categoryId", category)
            .put("title", title).put("content", BODY).set("mediaIds", json.valueToTree(media)).toString();
    }

    private HttpRequest request(String member, String key, String body) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/posts"))
            .header("Content-Type", "application/json").header("Idempotency-Key", key);
        if (member != null) {
            builder.header("Authorization", "Bearer " + member);
        }
        return builder.POST(HttpRequest.BodyPublishers.ofString(body)).build();
    }

    private HttpResponse<String> send(String member, String key, String body) throws Exception {
        return client.send(request(member, key, body), HttpResponse.BodyHandlers.ofString());
    }

    private int countPosts(String title) {
        return jdbc.sql("SELECT COUNT(*) FROM post WHERE title=?").param(title).query(Integer.class).single();
    }
}
