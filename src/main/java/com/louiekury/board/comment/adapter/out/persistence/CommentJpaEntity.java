package com.louiekury.board.comment.adapter.out.persistence;

import jakarta.persistence.*;
import com.louiekury.board.global.persistence.BaseEntity;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "post_comment")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CommentJpaEntity extends BaseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(columnDefinition = "char(36)")
    private String uuid;
    private long postId;
    private Long parentCommentId;
    @Column(columnDefinition = "char(36)")
    private String authorUuid;
    @Column(columnDefinition = "json")
    private String authorProfile;
    @Column(columnDefinition = "char(64)")
    private String creationHash;
    private byte depth;
    @Column(length = 2000)
    private String content;

    CommentJpaEntity(String uuid, long postId, Long parentId, String authorUuid, String profile,
                     int depth, String content, String creationHash) {
        this.uuid = uuid;
        this.postId = postId;
        this.parentCommentId = parentId;
        this.authorUuid = authorUuid;
        this.authorProfile = profile;
        this.depth = (byte) depth;
        this.content = content;
        this.creationHash = creationHash;
    }

    void updateContent(String content) {
        this.content = content;
        markEdited();
    }
}
