package com.louiekury.board.board.adapter.in.web.dto.request;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.hibernate.validator.constraints.CodePointLength;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@Builder(access = AccessLevel.PRIVATE)
public class BoardNameRequestDto {

    @NotBlank
    @CodePointLength(max = 100)
    private final String name;

    @JsonCreator
    public static BoardNameRequestDto of(@JsonProperty("name") String name) {
        return BoardNameRequestDto.builder().name(name).build();
    }
}
