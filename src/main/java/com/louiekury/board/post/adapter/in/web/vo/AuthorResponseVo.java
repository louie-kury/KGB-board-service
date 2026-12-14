package com.louiekury.board.post.adapter.in.web.vo;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class AuthorResponseVo {

    private final UUID memberUuid;
    private final String nickname;
    @JsonProperty("profileMedia")
    private final ProfileMediaVo profileMediaVo;

    public String getProfileImageUrl() {
        return profileMediaVo == null ? null : "/api/media/" + profileMediaVo.getMediaId();
    }
}
