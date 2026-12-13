package com.louiekury.board.post.application.port.in.command;

import com.louiekury.board.post.application.port.in.dto.AttachPostImageRequestDto;

public interface AttachPostImageUseCase {

    void attach(AttachPostImageRequestDto attachPostImageRequestDto);
}
