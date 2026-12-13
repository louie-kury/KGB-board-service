package com.louiekury.board.category.adapter.out.mysql;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

@Converter
public class CategoryUuidConverter implements AttributeConverter<String, String> {
    // 03_seed.sql의 건강 카테고리와 기존 게시글 FK는 그대로 유지한다.
    private static final String HEALTH_KEY = "ct000000-0000-4000-8000-000000000001";
    private static final String HEALTH_UUID = UUID.nameUUIDFromBytes(
            HEALTH_KEY.getBytes(StandardCharsets.UTF_8)).toString();

    @Override
    public String convertToDatabaseColumn(String categoryUuid) {
        return HEALTH_UUID.equalsIgnoreCase(categoryUuid) ? HEALTH_KEY : categoryUuid;
    }

    @Override
    public String convertToEntityAttribute(String storedCategoryUuid) {
        return HEALTH_KEY.equals(storedCategoryUuid) ? HEALTH_UUID : storedCategoryUuid;
    }
}
