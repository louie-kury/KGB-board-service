package com.louiekury.board.post.adapter.out.client;

import com.louiekury.board.post.application.port.out.CreatePostMediaPort;
import com.louiekury.board.shared.exception.BusinessException;
import com.louiekury.board.shared.exception.ErrorCode;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.JsonNode;

@Component
class PostMediaClientAdapter implements CreatePostMediaPort {

    private static final String USAGE = "POST_ATTACHMENT";
    private final RestClient client;

    PostMediaClientAdapter(@Value("${board.media.base-url:}") String baseUrl) {
        this.client = baseUrl.isBlank() ? null : BoardServiceClient.create(baseUrl);
    }

    @Override
    public void createPostAttachments(String authorization, List<String> mediaIds) {
        if (client == null) {
            throw new BusinessException(ErrorCode.MEDIA_UNAVAILABLE);
        }
        try {
            JsonNode response = client.get().uri("/api/media/policies?usage=POST_ATTACHMENT")
                .header(HttpHeaders.AUTHORIZATION, authorization).retrieve().body(JsonNode.class);
            JsonNode policy = response == null ? null : response.path("data");
            if (policy == null || !USAGE.equals(policy.path("usage").asString(""))
                    || !policy.path("maxAttachments").isIntegralNumber() || policy.get("maxAttachments").asLong() < 0) {
                throw new BusinessException(ErrorCode.MEDIA_UNAVAILABLE);
            }
            if (mediaIds.size() > policy.get("maxAttachments").asLong()) {
                throw new BusinessException(ErrorCode.ATTACHMENT_LIMIT_EXCEEDED);
            }
            for (String id : mediaIds) {
                JsonNode detail = getDetail(authorization, id);
                if (detail == null || !detail.path("data").isObject()) {
                    throw new BusinessException(ErrorCode.MEDIA_UNAVAILABLE);
                }
                JsonNode data = detail.get("data");
                if (!id.equals(data.path("mediaId").asString("")) || !"READY".equals(data.path("status").asString(""))
                        || !USAGE.equals(data.path("usage").asString(""))) {
                    throw new BusinessException(ErrorCode.MEDIA_NOT_READY);
                }
            }
        } catch (RestClientException exception) {
            throw new BusinessException(ErrorCode.MEDIA_UNAVAILABLE);
        }
        // The media service has no attachment reservation/commit contract yet.
        throw new BusinessException(ErrorCode.MEDIA_UNAVAILABLE);
    }

    private JsonNode getDetail(String authorization, String id) {
        try {
            return client.get().uri("/api/media/{id}", id)
                .header(HttpHeaders.AUTHORIZATION, authorization).retrieve().body(JsonNode.class);
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().value() == 404) {
                throw new BusinessException(ErrorCode.MEDIA_NOT_READY);
            }
            throw exception;
        }
    }
}
