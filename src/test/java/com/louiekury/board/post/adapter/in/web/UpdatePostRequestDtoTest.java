package com.louiekury.board.post.adapter.in.web;

import com.louiekury.board.post.adapter.in.web.dto.request.UpdatePostRequestDto;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UpdatePostRequestDtoTest {
    private final ObjectMapper json = new ObjectMapper();

    @Test
    void omittedFieldsRemainUnchanged() {
        var command = UpdatePostRequestDto.toCommand(json.readTree("{\"title\":\"새 제목\"}"));
        assertTrue(command.isValid());
        assertFalse(command.isEmpty());
        assertEquals("새 제목", command.getTitle());
        assertNull(command.getContent());
        assertTrue(command.getMediaIds().isEmpty());
    }

    @Test
    void rejectsExplicitNullUnknownFieldsAndNonStringMediaIds() {
        for (String body : new String[]{"{\"content\":null}", "{\"author\":{}}", "{\"mediaIds\":[1]}", "[]"}) {
            assertFalse(UpdatePostRequestDto.toCommand(json.readTree(body)).isValid(), body);
        }
    }

    @Test
    void distinguishesEmptyPatchFromEmptyMediaList() {
        assertTrue(UpdatePostRequestDto.toCommand(json.readTree("{}")).isEmpty());
        var command = UpdatePostRequestDto.toCommand(json.readTree("{\"mediaIds\":[]}"));
        assertTrue(command.isValid());
        assertFalse(command.isEmpty());
    }
}
