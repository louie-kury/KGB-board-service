package com.louiekury.board.post.adapter.out.mysql.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Embeddable
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ReactionRequestId implements Serializable {
    @Column(name = "reaction_key", length = 128, nullable = false)
    private String reactionKey;

    @Column(name = "request_id", length = 128, nullable = false)
    private String requestId;

    public ReactionRequestId(String reactionKey, String requestId) {
        this.reactionKey = reactionKey;
        this.requestId = requestId;
    }
}
