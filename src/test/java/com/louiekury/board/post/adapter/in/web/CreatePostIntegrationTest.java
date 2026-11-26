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
    private static final java.util.concurrent.ExecutorService dependencyWorkers =
        java.util.concurrent.Executors.newFixedThreadPool(16);
    private static final java.util.concurrent.atomic.AtomicReference<Runnable> mediaPolicyProbe =
        new java.util.concurrent.atomic.AtomicReference<>();
    private static final String TOPIC = "reaction-it-" + UUID.randomUUID();
    private static final String GROUP = TOPIC + "-group";
    @Autowired private org.springframework.kafka.config.KafkaListenerEndpointRegistry listeners;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private ObjectMapper json;

    @LocalServerPort
    private int port;

    private final HttpClient client = HttpClient.newHttpClient();

    @DynamicPropertySource
    static void configureTestDependencies(DynamicPropertyRegistry properties) throws IOException {
        properties.add("board.reactions.topic", () -> TOPIC);
        properties.add("board.reactions.group", () -> GROUP);
        dependencies = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 128);
        dependencies.setExecutor(dependencyWorkers);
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
            Runnable probe = mediaPolicyProbe.getAndSet(null);
            if (probe != null) {
                probe.run();
            }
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
            dependencyWorkers.shutdownNow();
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
    void publicReadsAndOwnerMutations() throws Exception {
        String title = newTitle();
        String requestKey = key();
        String original = payload(title, CATEGORY, List.of());
        var created = send("test-member", requestKey, original);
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
        assertEquals(2, data.path("viewCount").asLong());
        assertEquals(2, first.path("viewCount").asLong());
        var secondRead = call("GET", "/" + id, null, null);
        assertEquals(3, json.readTree(secondRead.body()).path("data").path("viewCount").asLong());
        var listFields = java.util.Set.of("postId", "boardId", "category", "title", "author", "likeCount",
            "viewCount", "commentCount", "likedByMe", "createdAt", "updatedAt");
        assertEquals(listFields, first.propertyNames());
        var detailFields = new java.util.HashSet<>(listFields);
        detailFields.addAll(List.of("content", "media"));
        assertEquals(detailFields, data.propertyNames());
        assertEquals(java.util.Set.of("memberId", "nickname", "profileMedia"), first.path("author").propertyNames());
        assertEquals(401, call("DELETE", "/" + id, null, null).statusCode());
        assertEquals(403, call("DELETE", "/" + id, "other-member", null).statusCode());
        assertEquals(403, call("PATCH", "/" + id, "other-member", "{\"title\":\"x\"}").statusCode());
        assertEquals(400, call("PATCH", "/" + id, "test-member", "{}").statusCode());
        var changed = call("PATCH", "/" + id, "test-member", "{\"title\":\"changed\"}");
        assertEquals(200, changed.statusCode(), changed.body());
        var updated = json.readTree(changed.body()).path("data");
        assertEquals("changed", updated.path("title").asString());
        assertEquals(3, updated.path("viewCount").asLong());
        var replay = send("test-member", requestKey, original);
        assertEquals(201, replay.statusCode(), replay.body());
        assertEquals(json.readTree(created.body()), json.readTree(replay.body()));
        assertEquals(409, send("test-member", requestKey, payload("changed", CATEGORY, List.of())).statusCode());
        assertEquals(BODY, updated.path("content").asString());
        assertTrue(updated.path("updatedAt").isString());
        assertEquals(204, call("DELETE", "/" + id, "test-member", null).statusCode());
        assertEquals(404, call("GET", "/" + id, null, null).statusCode());
        assertEquals(404, call("PATCH", "/" + id, "test-member", "{\"content\":\"x\"}").statusCode());
        assertEquals(400, call("GET", "?boardId=" + BOARD + "&page=-1", null, null).statusCode());
    }

    @Test
    void attachmentValidationLeavesPostUnlocked() throws Exception {
        String id = freshPost();
        var unlocked = new CompletableFuture<Boolean>();
        mediaPolicyProbe.set(() -> {
            try {
                jdbc.sql("SELECT id FROM post WHERE uuid=? FOR UPDATE NOWAIT").param(id).query(Long.class).single();
                unlocked.complete(true);
            } catch (RuntimeException error) {
                unlocked.completeExceptionally(error);
            }
        });
        try {
            var response = call("PATCH", "/" + id, "test-member",
                json.writeValueAsString(java.util.Map.of("mediaIds", List.of(READY_MEDIA))));
            assertEquals(503, response.statusCode(), response.body());
            assertTrue(unlocked.get(5, java.util.concurrent.TimeUnit.SECONDS));
        } finally {
            mediaPolicyProbe.set(null);
        }
    }

    @Test
    void concurrentDetailReadsEachCountOnce() throws Exception {
        String id = freshPost();
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/posts/" + id)).GET().build();
        var pending = new java.util.ArrayList<CompletableFuture<HttpResponse<String>>>();
        for (int i = 0; i < 12; i++) {
            pending.add(client.sendAsync(request, HttpResponse.BodyHandlers.ofString()));
        }
        var counts = new java.util.TreeSet<Long>();
        for (var future : pending) {
            var response = future.get();
            assertEquals(200, response.statusCode(), response.body());
            counts.add(json.readTree(response.body()).path("data").path("viewCount").asLong());
        }
        assertEquals(12, counts.size());
        assertEquals(2L, counts.first());
        assertEquals(13L, counts.last());
    }

    @Test
    void headReadsPreserveViewCountAndVisibility() throws Exception {
        String id = freshPost();
        var head = call("HEAD", "/" + id, null, null);
        assertEquals(200, head.statusCode());
        assertTrue(head.body().isEmpty());
        var listing = call("GET", "?boardId=" + BOARD + "&size=1", null, null);
        var item = json.readTree(listing.body()).path("data").path("content").get(0);
        assertEquals(id, item.path("postId").asString());
        assertEquals(1, item.path("viewCount").asLong());
        assertEquals(204, call("DELETE", "/" + id, "test-member", null).statusCode());
        assertEquals(404, call("HEAD", "/" + id, null, null).statusCode());
    }

    @Autowired
    private javax.sql.DataSource dataSource;

    @Test
    void viewsAndCommentsUseIndependentLocks() throws Exception {
        String id = freshPost();
        var uri = URI.create("http://127.0.0.1:" + port + "/api/posts/" + id);
        try (var connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try (var postLock = connection.prepareStatement("SELECT id FROM post WHERE uuid=? FOR UPDATE")) {
                postLock.setString(1, id);
                postLock.executeQuery().close();
                var request = HttpRequest.newBuilder(uri).timeout(java.time.Duration.ofSeconds(5)).GET().build();
                var response = client.send(request, HttpResponse.BodyHandlers.ofString());
                assertEquals(200, response.statusCode(), response.body());
            } finally {
                connection.rollback();
            }
            try (var viewLock = connection.prepareStatement(
                    "SELECT view_count FROM post_view_count WHERE post_uuid=? FOR UPDATE")) {
                viewLock.setString(1, id);
                viewLock.executeQuery().close();
                var request = HttpRequest.newBuilder(URI.create(uri + "/comments"))
                    .timeout(java.time.Duration.ofSeconds(5))
                    .header("Authorization", "Bearer test-member")
                    .header("Idempotency-Key", key())
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(java.util.Map.of("content", "test"))))
                    .build();
                var response = client.send(request, HttpResponse.BodyHandlers.ofString());
                assertEquals(201, response.statusCode(), response.body());
            } finally {
                connection.rollback();
            }
        }
    }

    private String freshPost() throws Exception {
        var created = send("test-member", key(), payload(newTitle(), CATEGORY, List.of()));
        assertEquals(201, created.statusCode(), created.body());
        return json.readTree(created.body()).path("data").path("postId").asString();
    }

    private JsonNode commentRequest(int status, String method, String path, String member, String key, String body) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/" + path))
            .header("Content-Type", "application/json");
        if (member != null) builder.header("Authorization", "Bearer " + member);
        if (key != null) builder.header("Idempotency-Key", key);
        var response = client.send(builder.method(method, body == null ? HttpRequest.BodyPublishers.noBody()
            : HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(status, response.statusCode(), response.body());
        return response.body().isEmpty() ? null : json.readTree(response.body());
    }

    @Test
    void softDeleteDoesNotTurnAnUneditedPostOrCommentIntoAnEdit() throws Exception {
        String post = freshPost();
        var comment = commentRequest(201, "POST", "posts/" + post + "/comments", "test-member", key(),
            "{\"content\":\"original\"}").path("data").path("commentId").asString();
        commentRequest(204, "DELETE", "comments/" + comment, "test-member", null, null);
        assertEquals(204, call("DELETE", "/" + post, "test-member", null).statusCode());

        assertEquals(1, jdbc.sql("""
            SELECT COUNT(*) FROM post p JOIN post_comment c ON c.post_id=p.id
            WHERE p.uuid=? AND c.uuid=?
              AND p.created_at IS NOT NULL AND c.created_at IS NOT NULL
              AND p.updated_at IS NULL AND c.updated_at IS NULL
              AND p.deleted_at IS NOT NULL AND c.deleted_at IS NOT NULL
            """).params(post, comment).query(Integer.class).single());
    }

    @Test
    void commentAndReplyLifecycle() throws Exception {
        String post = freshPost();
        String list = "posts/" + post + "/comments";
        String body = "{\"content\":\"root\"}";
        String key = key();
        commentRequest(401, "POST", list, null, key, body);
        var root = commentRequest(201, "POST", list, "other-member", key, body).path("data");
        String id = root.path("commentId").asString();
        String item = "comments/" + id;
        assertEquals(1, root.path("depth").asInt());
        assertEquals(id, commentRequest(201, "POST", list, "other-member", key, body).path("data").path("commentId").asString());
        commentRequest(409, "POST", list, "other-member", key, "{\"content\":\"different\"}");
        commentRequest(403, "DELETE", item, "test-member", null, null);
        commentRequest(403, "PATCH", item, "test-member", null, body);
        assertEquals("edited", commentRequest(200, "PATCH", item, "other-member", null, "{\"content\":\"edited\"}")
            .path("data").path("content").asString());
        String reply = "{\"content\":\"reply\",\"parentCommentId\":\"" + id + "\"}";
        var child = commentRequest(201, "POST", list, "test-member", key(), reply).path("data");
        assertEquals(2, child.path("depth").asInt());
        String childItem = "comments/" + child.path("commentId").asString();
        commentRequest(409, "PATCH", item, "other-member", null, body);
        commentRequest(401, "GET", item + "/replies", null, null, null);
        assertEquals(1, commentRequest(200, "GET", item + "/replies", "other-member", null, null)
            .path("data").path("totalElements").asInt());
        commentRequest(200, "PATCH", childItem, "test-member", null, body);
        commentRequest(204, "DELETE", item, "other-member", null, null);
        var page = commentRequest(200, "GET", list, null, null, null).path("data");
        assertEquals(1, page.path("totalElements").asInt());
        var placeholder = page.path("content").get(0);
        assertTrue(placeholder.path("deleted").asBoolean());
        assertTrue(placeholder.path("author").isNull());
        assertTrue(placeholder.path("content").isNull());
        assertEquals(1, placeholder.path("replyCount").asInt());
        commentRequest(204, "DELETE", childItem, "test-member", null, null);
        assertEquals(0, commentRequest(200, "GET", list, null, null, null).path("data").path("totalElements").asInt());
        assertEquals(2, jdbc.sql("SELECT COUNT(*) FROM outbox WHERE aggregate_uuid IN (?,?)")
            .params(id, child.path("commentId").asString()).query(Integer.class).single());
    }

    @Test
    void replyDepthAndPostVisibility() throws Exception {
        String post = freshPost();
        String list = "posts/" + post + "/comments";
        String body = "{\"content\":\"text\"}";
        String parent = null;
        for (int depth = 1; depth <= 4; depth++) {
            var node = commentRequest(201, "POST", list, "test-member", key(), body).path("data");
            assertEquals(depth, node.path("depth").asInt());
            parent = node.path("commentId").asString();
            body = "{\"content\":\"next\",\"parentCommentId\":\"" + parent + "\"}";
        }
        commentRequest(409, "POST", list, "test-member", key(), body);
        commentRequest(400, "POST", "posts/" + freshPost() + "/comments", "test-member", key(), body);
        assertEquals(204, call("DELETE", "/" + post, "test-member", null).statusCode());
        commentRequest(404, "GET", list, null, null, null);
        commentRequest(404, "GET", "comments/" + parent + "/replies", "test-member", null, null);
        commentRequest(404, "POST", list, "test-member", key(), body);
    }
    @Test
    void concurrentCommentRetriesCreateOneRowAndOneEvent() throws Exception {
        String post = freshPost();
        String list = "posts/" + post + "/comments";
        String key = key();
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/" + list))
            .header("Authorization", "Bearer other-member").header("Idempotency-Key", key)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString("{\"content\":\"same\"}")).build();
        var first = client.sendAsync(request, HttpResponse.BodyHandlers.ofString());
        var second = client.sendAsync(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(201, first.get().statusCode(), first.get().body());
        assertEquals(201, second.get().statusCode(), second.get().body());
        var id = json.readTree(first.get().body()).path("data").path("commentId").asString();
        assertEquals(id, json.readTree(second.get().body()).path("data").path("commentId").asString());
        var page = commentRequest(200, "GET", list + "?page=0&size=1", null, null, null).path("data");
        assertEquals(1, page.path("totalElements").asInt());
        assertTrue(page.path("content").get(0).path("likedByMe").isNull());
        assertEquals(1, jdbc.sql("SELECT COUNT(*) FROM outbox WHERE aggregate_uuid=?").param(id)
            .query(Integer.class).single());
        commentRequest(400, "POST", list, "other-member", key(), "{\"content\":\" \"}");
        commentRequest(400, "GET", list + "?page=-1", null, null, null);
    }
    @Autowired
    private org.springframework.kafka.core.KafkaTemplate<String, String> kafka;

    @Test
    @EnabledIfEnvironmentVariable(named = "KAFKA_BOOTSTRAP_SERVERS", matches = ".+")
    void quarantinesInvalidReactionAndAppliesFollowingRecord() throws Exception {
        String id = freshPost();
        String reactionKey = "POST:" + id + ":" + MEMBER;
        String requestId = key();
        String valid = json.writeValueAsString(java.util.Map.of("target", "POST", "uuid", id,
            "memberId", MEMBER, "requestId", requestId, "liked", true));
        try (var reader = new org.apache.kafka.clients.consumer.KafkaConsumer<String, String>(
                java.util.Map.of("bootstrap.servers", System.getenv("KAFKA_BOOTSTRAP_SERVERS"),
                    "group.id", key(), "auto.offset.reset", "earliest"),
                new org.apache.kafka.common.serialization.StringDeserializer(),
                new org.apache.kafka.common.serialization.StringDeserializer())) {
            reader.subscribe(List.of(TOPIC + ".DLT"));
            kafka.send(TOPIC, 0, "invalid-" + id, valid).get();
            var sent = kafka.send(TOPIC, 0, reactionKey, valid).get().getRecordMetadata();
            try (var admin = org.apache.kafka.clients.admin.Admin.create(java.util.Map.of(
                    "bootstrap.servers", System.getenv("KAFKA_BOOTSTRAP_SERVERS")))) {
                awaitOffset(admin, new org.apache.kafka.common.TopicPartition(TOPIC, 0), sent.offset() + 1);
            }
            assertEquals(1, jdbc.sql("SELECT COUNT(*) FROM reaction_request WHERE reaction_key=? AND request_id=?")
                .params(reactionKey, requestId).query(Integer.class).single());
            long deadline = System.nanoTime() + java.time.Duration.ofSeconds(15).toNanos();
            while (System.nanoTime() < deadline) {
                for (var record : reader.poll(java.time.Duration.ofMillis(250))) {
                    if (("invalid-" + id).equals(record.key())) {
                        assertEquals(valid, record.value());
                        return;
                    }
                }
            }
            throw new AssertionError("Invalid reaction was not published to the DLT");
        }
    }

    private void accepted(String target, String member, String key, boolean liked) throws Exception {
        var receipt = commentRequest(202, liked ? "PUT" : "DELETE", target + "/like", member, key, null).path("data");
        assertEquals(key, receipt.path("requestId").asString());
        assertEquals(liked, receipt.path("requestedLiked").asBoolean());
        assertFalse(receipt.has("likeCount"));
    }

    private void awaitOffset(org.apache.kafka.clients.admin.Admin admin, org.apache.kafka.common.TopicPartition partition,
                             long end) throws Exception {
        if (end == 0) return; // An empty partition has no offset to acknowledge.
        long deadline = System.nanoTime() + java.time.Duration.ofSeconds(45).toNanos();
        while (System.nanoTime() < deadline) {
            var offsets = admin.listConsumerGroupOffsets(GROUP).partitionsToOffsetAndMetadata().get();
            var offset = offsets.get(partition);
            if (offset != null && offset.offset() >= end) return;
            Thread.sleep(100);
        }
        throw new AssertionError("Group did not commit through " + partition + " offset " + end);
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "KAFKA_BOOTSTRAP_SERVERS", matches = ".+")
    void kafkaReactionReplayAndRestart() throws Exception {
        String post = "posts/" + freshPost();
        String list = post + "/comments";
        String root = commentRequest(201, "POST", list, "other-member", key(), "{\"content\":\"root\"}")
            .path("data").path("commentId").asString();
        String child = commentRequest(201, "POST", list, "other-member", key(),
            "{\"parentCommentId\":\"" + root + "\",\"content\":\"child\"}").path("data").path("commentId").asString();
        var targets = List.of(post, "comments/" + root, "comments/" + child);
        var reads = List.of(post, list, "comments/" + root + "/replies");
        var originals = new java.util.ArrayList<String>();
        var registry = listeners;
        var consumer = registry.getListenerContainer("reaction-batch");
        // A receipt must be available even while the consumer is offline.
        if (consumer != null) consumer.stop();
        try (var admin = org.apache.kafka.clients.admin.Admin.create(java.util.Map.of(
                "bootstrap.servers", System.getenv("KAFKA_BOOTSTRAP_SERVERS")))) {
            for (String target : targets) {
                String initial = key();
                originals.add(initial);
                commentRequest(401, "PUT", target + "/like", null, initial, null);
                accepted(target, "test-member", initial, true);
                accepted(target, "other-member", key(), true);
                String cancel = key();
                accepted(target, "test-member", cancel, false);
                accepted(target, "test-member", initial, true);
                accepted(target, "test-member", cancel, false);
                accepted(target, "test-member", initial, true);
            }
            assertEquals(0, commentRequest(200, "GET", post, "test-member", null, null)
                .path("data").path("likeCount").asInt());
            var info = admin.describeTopics(List.of(TOPIC)).allTopicNames().get().get(TOPIC);
            var partitions = new java.util.HashMap<org.apache.kafka.common.TopicPartition,org.apache.kafka.clients.admin.OffsetSpec>();
            for (var part : info.partitions()) {
                partitions.put(new org.apache.kafka.common.TopicPartition(TOPIC, part.partition()),
                    org.apache.kafka.clients.admin.OffsetSpec.latest());
            }
            var ends = admin.listOffsets(partitions).all().get();
            consumer.start();
            for (int pass = 0; pass < 3; pass++) {
                for (var e : ends.entrySet()) awaitOffset(admin,e.getKey(),e.getValue().offset());
                for (int i = 0; i < targets.size(); i++) {
                    for (String viewer : List.of("test-member","other-member")) {
                        var data = commentRequest(200,"GET",reads.get(i),viewer,null,null).path("data");
                        var row = i == 0 ? data : data.path("content").get(0);
                        assertEquals(1,row.path("likeCount").asInt());
                        assertEquals(viewer.equals("other-member"),row.path("likedByMe").asBoolean());
                    }
                }
                if (pass == 0) {
                    consumer.stop();
                    // Recreate the DB-committed / Kafka-offset-uncommitted recovery position.
                    var rewind = new java.util.HashMap<org.apache.kafka.common.TopicPartition,org.apache.kafka.clients.consumer.OffsetAndMetadata>();
                    for (var partition : partitions.keySet())
                        rewind.put(partition,new org.apache.kafka.clients.consumer.OffsetAndMetadata(0));
                    admin.alterConsumerGroupOffsets(GROUP,rewind).all().get();
                    consumer.start();
                } else if (pass == 1) {
                    // Old HTTP retries at NEW offsets must not undo the committed cancellation.
                    for (int i = 0; i < targets.size(); i++) accepted(targets.get(i), "test-member", originals.get(i), true);
                    ends = admin.listOffsets(partitions).all().get();
                }
            }
            commentRequest(204, "DELETE", post, "test-member", null, null);
            for (var target : targets) commentRequest(404,"PUT",target + "/like","test-member",key(),null);
        } finally {
            if (consumer != null && !consumer.isRunning()) consumer.start();
        }
    }
    @Test
    @EnabledIfEnvironmentVariable(named = "KAFKA_BOOTSTRAP_SERVERS", matches = ".+")
    void hundredConcurrentLikesCountOnce() throws Exception {
        String post = "posts/" + freshPost();
        var pending = new java.util.ArrayList<CompletableFuture<HttpResponse<String>>>();
        for (int i = 0; i < 100; i++) {
            var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/" + post + "/like"))
                .header("Authorization", "Bearer test-member").header("Idempotency-Key", key())
                .PUT(HttpRequest.BodyPublishers.noBody()).build();
            pending.add(client.sendAsync(request, HttpResponse.BodyHandlers.ofString()));
        }
        for (var future : pending) {
            var response = future.get();
            assertEquals(202, response.statusCode(), response.body());
        }
        String reaction = "POST:" + post.substring(6) + ":" + MEMBER;
        long deadline = System.nanoTime() + java.time.Duration.ofSeconds(45).toNanos();
        int processed;
        do {
            processed = jdbc.sql("SELECT COUNT(*) FROM reaction_request WHERE reaction_key=?").param(reaction)
                .query(Integer.class).single();
            if (processed == 100) break;
            Thread.sleep(100);
        } while (System.nanoTime() < deadline);
        assertEquals(100,processed);
        var row = commentRequest(200,"GET",post,"test-member",null,null).path("data");
        assertEquals(1,row.path("likeCount").asInt());
        assertTrue(row.path("likedByMe").asBoolean());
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
