package com.louiekury.board.post.adapter.out.client;

import com.louiekury.board.post.application.model.AuthorResult;
import com.louiekury.board.post.application.model.MediaReference;
import com.louiekury.board.post.application.port.out.GetAuthorPort;
import com.louiekury.board.shared.exception.BusinessException;
import com.louiekury.board.shared.exception.ErrorCode;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.JsonNode;

@Component
class IdentityClientAdapter implements GetAuthorPort {

    private final RestClient client;

    IdentityClientAdapter(@Value("${board.identity.base-url:}") String baseUrl) {
        this.client = baseUrl.isBlank() ? null : BoardServiceClient.create(baseUrl);
    }

    @Override
    public AuthorResult getAuthor(String authorization) {
        if (authorization == null || !authorization.regionMatches(true, 0, "Bearer ", 0, 7)
                || authorization.substring(7).isBlank()) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        if (client == null) {
            throw new BusinessException(ErrorCode.IDENTITY_UNAVAILABLE);
        }
        try {
            JsonNode response = client.get().uri("/api/members/me")
                .header(HttpHeaders.AUTHORIZATION, authorization).retrieve().body(JsonNode.class);
            JsonNode profile = response == null ? null : response.path("data");
            if (profile == null || !profile.path("memberId").isString() || !profile.path("nickname").isString()
                    || profile.get("nickname").asString().isBlank()) {
                throw new BusinessException(ErrorCode.IDENTITY_UNAVAILABLE);
            }
            String id = profile.get("memberId").asString();
            if (!UUID.fromString(id).toString().equalsIgnoreCase(id)) {
                throw new BusinessException(ErrorCode.IDENTITY_UNAVAILABLE);
            }
            return AuthorResult.of(UUID.fromString(id).toString(), profile.get("nickname").asString(),
                getMedia(profile.path("profileMedia")), actorRole(profile));
        } catch (RestClientResponseException exception) {
            switch (exception.getStatusCode().value()) {
                case 401 -> throw new BusinessException(ErrorCode.UNAUTHORIZED);
                case 403 -> throw new BusinessException(ErrorCode.ACCOUNT_UNAVAILABLE);
                default -> throw new BusinessException(ErrorCode.IDENTITY_UNAVAILABLE);
            }
        } catch (RestClientException | IllegalArgumentException exception) {
            throw new BusinessException(ErrorCode.IDENTITY_UNAVAILABLE);
        }
    }

    private String actorRole(JsonNode profile) {
        var type = profile.path("userType");
        if (!type.isString()) return null;
        return switch (type.asString()) {
            case "CAREGIVER", "VETERINARIAN" -> type.asString();
            default -> null;
        };
    }

    private MediaReference getMedia(JsonNode media) {
        if (media.isNull() || media.isMissingNode()) {
            return null;
        }
        if (!media.path("mediaId").isString() || !media.path("fileName").isString()
                || !media.path("contentType").isString() || !media.path("fileSize").isIntegralNumber()
                || !media.path("fileUrl").isString()) {
            throw new BusinessException(ErrorCode.IDENTITY_UNAVAILABLE);
        }
        return MediaReference.of(media.get("mediaId").asString(), media.get("fileName").asString(),
            media.get("contentType").asString(), media.get("fileSize").asLong(), media.get("fileUrl").asString());
    }
}
