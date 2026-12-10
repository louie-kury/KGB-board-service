package com.louiekury.board.post.application.port.out;

import com.louiekury.board.post.application.port.in.dto.PostLikeRequestDto;
import java.util.List;

public interface PostLikeRepositoryPort {
    boolean reserveForKafkaOrApply(PostLikeRequestDto postLikeRequestDto, int immediateLimit);
    boolean hasRequest(PostLikeRequestDto postLikeRequestDto);
    void applyBatch(List<PostLikeRequestDto> postLikeRequestDtoList);
}
