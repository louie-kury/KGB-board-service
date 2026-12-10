package com.louiekury.board.post.application.port.in.command;

import com.louiekury.board.post.application.port.in.dto.PostLikeRequestDto;
import java.util.List;

public interface ApplyPostLikeBatchUseCase {
    void applyBatch(List<PostLikeRequestDto> postLikeRequestDtoList);
}
