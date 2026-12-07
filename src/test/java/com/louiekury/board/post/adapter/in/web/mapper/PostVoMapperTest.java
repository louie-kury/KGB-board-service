package com.louiekury.board.post.adapter.in.web.mapper;

import com.louiekury.board.common.response.BaseResponseEntity;
import com.louiekury.board.post.application.port.in.dto.PostDetailResultDto;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

class PostVoMapperTest {

    @Test
    void returnsOnePageWithTheCategoryOfEachPost() {
        String categoryUuid = "ca000000-0000-4000-8000-000000000001";
        String authorUuid = "ae000000-0000-4000-8000-000000000001";
        var categorized = PostDetailResultDto.builder().authorUuid(authorUuid).categoryUuid(categoryUuid).categoryName("일상").build();
        var uncategorized = PostDetailResultDto.builder().authorUuid(authorUuid).build();
        var page = new PageImpl<>(List.of(categorized, uncategorized), PageRequest.of(0, 20), 2);

        var response = BaseResponseEntity.ok(new PostVoMapper().toPostPageResponseVo(page));
        var json = JsonMapper.builder().build().valueToTree(response);

        assertThat(json.at("/data/content").isArray()).isTrue();
        assertThat(json.at("/data/content/0/category/categoryUuid").asString()).isEqualTo(categoryUuid);
        assertThat(json.at("/data/content/0/category/name").asString()).isEqualTo("일상");
        assertThat(json.at("/data/content/1/category").isNull()).isTrue();
        assertThat(json.at("/data/totalElements").asInt()).isEqualTo(2);
    }
}
