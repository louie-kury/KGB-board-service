package com.louiekury.board.post.adapter.out.media;

import com.louiekury.board.post.application.port.out.PostImageLinkPort;
import com.louiekury.board.post.domain.exception.PostImageLinkException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Component
public class MediaPostImageLinkAdapter implements PostImageLinkPort {
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final Duration TOKEN_LIFETIME = Duration.ofSeconds(30);
    private static final Base64.Encoder URL = Base64.getUrlEncoder().withoutPadding();

    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
    private final String serviceUrl;
    private final byte[] secret;

    public MediaPostImageLinkAdapter(
            @Value("${media.service-url:http://media-service:8082}") String serviceUrl,
            @Value("${media.internal-token-secret:}") String secret) {
        this.serviceUrl = serviceUrl == null ? "" : serviceUrl.replaceAll("/+$", "");
        this.secret = secret == null ? new byte[0] : secret.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public Set<UUID> findLinkedMediaIds(UUID postId) {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(serviceUrl
                    + "/api/media/attachments?targetType=POST&targetUuid=" + postId))
                    .timeout(Duration.ofSeconds(3)).GET().build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new PostImageLinkException();
            }
            JsonNode items = JSON.readTree(response.body()).path("data");
            if (!items.isArray()) {
                throw new PostImageLinkException();
            }
            Set<UUID> mediaIdSet = new LinkedHashSet<>();
            for (JsonNode item : items) {
                if (!postId.toString().equalsIgnoreCase(item.path("targetUuid").asString())) {
                    throw new PostImageLinkException();
                }
                mediaIdSet.add(UUID.fromString(item.path("mediaId").asString()));
            }
            return mediaIdSet;
        } catch (InterruptedException interruptedException) {
            Thread.currentThread().interrupt();
            throw new PostImageLinkException();
        } catch (java.io.IOException | RuntimeException exception) {
            throw new PostImageLinkException();
        }
    }

    @Override
    public void link(UUID postId, UUID mediaId, UUID uploaderId) {
        send(postId, "POST", "{\"mediaId\":\"" + mediaId + "\",\"uploaderId\":\"" + uploaderId + "\"}");
    }

    @Override
    public void replace(UUID postId, List<UUID> mediaIds, UUID uploaderId) {
        String ids = mediaIds.stream().map((UUID id) -> "\"" + id + "\"").collect(Collectors.joining(","));
        send(postId, "PUT", "{\"uploaderId\":\"" + uploaderId + "\",\"mediaIds\":[" + ids + "]}");
    }

    private void send(UUID postId, String method, String body) {
        if (serviceUrl.isBlank() || secret.length < 32) {
            throw new PostImageLinkException();
        }
        HttpRequest request = HttpRequest.newBuilder(URI.create(serviceUrl + "/api/internal/posts/" + postId + "/attachments"))
                .timeout(Duration.ofSeconds(3))
                .header("Content-Type", "application/json")
                .header("X-Internal-Token", token())
                .method(method, HttpRequest.BodyPublishers.ofString(body))
                .build();
        try {
            HttpResponse<Void> response = client.send(request, HttpResponse.BodyHandlers.discarding());
            if (response.statusCode() / 100 != 2) {
                throw new PostImageLinkException();
            }
        } catch (PostImageLinkException failed) {
            throw failed;
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new PostImageLinkException();
        } catch (Exception failed) {
            throw new PostImageLinkException();
        }
    }

    private String token() {
        Instant issuedAt = Instant.now();
        String header = URL.encodeToString(("{\"alg\":\"" + algorithm() + "\"}").getBytes(StandardCharsets.UTF_8));
        String payload = URL.encodeToString(("{\"iss\":\"gateway\",\"aud\":[\"media-service\"],\"sub\":\"board-service\","
                + "\"scope\":\"post-attachments:link\",\"jti\":\"" + UUID.randomUUID() + "\",\"iat\":"
                + issuedAt.getEpochSecond() + ",\"exp\":" + issuedAt.plus(TOKEN_LIFETIME).getEpochSecond() + "}")
                .getBytes(StandardCharsets.UTF_8));
        String signingInput = header + "." + payload;
        try {
            Mac mac = Mac.getInstance(macAlgorithm());
            mac.init(new SecretKeySpec(secret, macAlgorithm()));
            return signingInput + "." + URL.encodeToString(mac.doFinal(signingInput.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception failed) {
            throw new PostImageLinkException();
        }
    }

    private String algorithm() {
        if (secret.length >= 64) {
            return "HS512";
        }
        return secret.length >= 48 ? "HS384" : "HS256";
    }

    private String macAlgorithm() {
        return switch (algorithm()) {
            case "HS512" -> "HmacSHA512";
            case "HS384" -> "HmacSHA384";
            default -> "HmacSHA256";
        };
    }
}
