package com.louiekury.board.board.adapter.in.web.dto.request;

import jakarta.validation.constraints.NotBlank;
import org.hibernate.validator.constraints.CodePointLength;
public record BoardNameRequest(@NotBlank @CodePointLength(max = 100) String name) {
}
