package com.louiekury.board.post.adapter.in.web.mapper;

import com.louiekury.board.common.response.BaseResponseEntity;
import com.louiekury.board.post.adapter.in.web.vo.PostPageResponseVo;
import com.louiekury.board.post.application.port.in.dto.PostResponseDto;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

class PostVoMapperTest {

    @Test
    void mapsPostPageToPublicResponse() {
        String authorUuid = "ae000000-0000-4000-8000-000000000001";
        PostResponseDto postResponseDto = PostResponseDto.builder().authorUuid(authorUuid).build();
        Page<PostResponseDto> postResponseDtoPage = new PageImpl<>(
                List.of(postResponseDto), PageRequest.of(0, 20), 1);

        BaseResponseEntity<PostPageResponseVo> postPageResponseEntity = BaseResponseEntity.ok(
                new PostVoMapper().toPostPageResponseVo(postResponseDtoPage));
        JsonNode jsonNode = JsonMapper.builder().build().valueToTree(postPageResponseEntity);

        assertThat(jsonNode.at("/data/content").isArray()).isTrue();
        assertThat(jsonNode.at("/data/content/0/category").isMissingNode()).isTrue();
        assertThat(jsonNode.at("/data/content/0/author/memberUuid").asString()).isEqualTo(authorUuid);
        assertThat(jsonNode.at("/data/postSummaryResponseVoList").isMissingNode()).isTrue();
        assertThat(jsonNode.at("/data/content/0/authorResponseVo").isMissingNode()).isTrue();
        assertThat(jsonNode.at("/data/totalElements").asInt()).isEqualTo(1);
    }
}
