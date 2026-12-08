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
    void returnsOnePageWithTheCategoryOfEachPost() {
        String categoryUuid = "ca000000-0000-4000-8000-000000000001";
        String authorUuid = "ae000000-0000-4000-8000-000000000001";
        PostResponseDto categorizedPostResponseDto = PostResponseDto.builder().authorUuid(authorUuid)
                .categoryUuid(categoryUuid).categoryName("일상").build();
        PostResponseDto uncategorizedPostResponseDto = PostResponseDto.builder().authorUuid(authorUuid).build();
        Page<PostResponseDto> postResponseDtoPage = new PageImpl<>(
                List.of(categorizedPostResponseDto, uncategorizedPostResponseDto), PageRequest.of(0, 20), 2);

        BaseResponseEntity<PostPageResponseVo> postPageResponseEntity = BaseResponseEntity.ok(
                new PostVoMapper().toPostPageResponseVo(postResponseDtoPage));
        JsonNode jsonNode = JsonMapper.builder().build().valueToTree(postPageResponseEntity);

        assertThat(jsonNode.at("/data/content").isArray()).isTrue();
        assertThat(jsonNode.at("/data/content/0/category/categoryUuid").asString()).isEqualTo(categoryUuid);
        assertThat(jsonNode.at("/data/content/0/category/name").asString()).isEqualTo("일상");
        assertThat(jsonNode.at("/data/content/1/category").isNull()).isTrue();
        assertThat(jsonNode.at("/data/content/0/author/memberUuid").asString()).isEqualTo(authorUuid);
        assertThat(jsonNode.at("/data/postSummaryResponseVoList").isMissingNode()).isTrue();
        assertThat(jsonNode.at("/data/content/0/categoryResponseVo").isMissingNode()).isTrue();
        assertThat(jsonNode.at("/data/content/0/authorResponseVo").isMissingNode()).isTrue();
        assertThat(jsonNode.at("/data/totalElements").asInt()).isEqualTo(2);
    }
}
