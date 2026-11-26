package com.louiekury.board.post.adapter.in.web.dto.request;

import com.louiekury.board.post.application.updatepost.UpdatePostCommand;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import tools.jackson.databind.JsonNode;

public final class UpdatePostRequestDto {
    private UpdatePostRequestDto() {}

    public static UpdatePostCommand toCommand(JsonNode patch) {
        boolean valid = patch.isObject() && Set.of("title", "content", "mediaIds").containsAll(patch.propertyNames());
        List<String> mediaIds = new ArrayList<>();
        if (patch.has("mediaIds")) {
            JsonNode ids = patch.get("mediaIds");
            valid &= ids.isArray();
            for (JsonNode id : ids) {
                valid &= id.isString();
                if (id.isString()) {
                    mediaIds.add(id.asString());
                }
            }
        }
        for (String field : List.of("title", "content")) {
            valid &= !patch.has(field) || patch.get(field).isString();
        }
        return UpdatePostCommand.of(valid, patch.isEmpty(), text(patch, "title"), text(patch, "content"), mediaIds);
    }

    private static String text(JsonNode patch, String key) {
        JsonNode value = patch.get(key);
        return value != null && value.isString() ? value.asString() : null;
    }
}
