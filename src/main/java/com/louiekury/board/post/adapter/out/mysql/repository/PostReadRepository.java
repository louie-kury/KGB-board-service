package com.louiekury.board.post.adapter.out.mysql.repository;

import com.louiekury.board.post.adapter.out.mysql.entity.PostEntity;
import com.louiekury.board.post.application.port.in.dto.PostResponseDto;
import com.louiekury.board.post.domain.model.PostDomain;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface PostReadRepository extends Repository<PostEntity, Long> {
    String FIELDS = """
            select p.uuid as postUuid, p.boardUuid as boardUuid, c.uuid as categoryUuid, c.name as categoryName,
                   p.authorUuid as authorUuid, coalesce(n.nickname, '알 수 없는 사용자') as nickname,
                   n.profileMediaId as profileMediaId,
                   p.title as title, p.createdAt as createdAt, p.updatedAt as updatedAt,
                   p.viewCount as viewCount, p.likeCount as likeCount,
                   (select count(cmt) from PostCommentEntity cmt
                    where cmt.postUuid = p.uuid and cmt.deletedAt is null) as commentCount,
                   case when :accountUuid is null then null
                        when exists (select l.id from PostLikeEntity l
                                     where l.postUuid = p.uuid and l.actorUuid = :accountUuid)
                        then true else false end as likedByMe
            """;
    String JOINS = """
             from PostEntity p
             left join CategoryEntity c on c.uuid = p.categoryUuid
             left join MemberNicknameEntity n on n.memberUuid = p.authorUuid and n.withdrawn = false
            """;
    String PUBLIC_POST = "p.deletedAt is null";
    String BOARD_FILTER = " where " + PUBLIC_POST + """
             and p.boardUuid = :boardUuid
             and (:categoryUuid is null or p.categoryUuid = :categoryUuid)
             and (:authorUuid is null or p.authorUuid = :authorUuid)
             and (:keyword is null or locate(:keyword, p.content) > 0
                  or locate(:keyword, coalesce(n.nickname, '알 수 없는 사용자')) > 0)
            """;

    @Query("select count(p) " + JOINS + BOARD_FILTER)
    long countPosts(@Param("boardUuid") String boardUuid, @Param("categoryUuid") String categoryUuid,
                    @Param("authorUuid") String authorUuid, @Param("keyword") String keyword);

    @Query(FIELDS + JOINS + BOARD_FILTER)
    List<PostView> findPosts(@Param("boardUuid") String boardUuid, @Param("categoryUuid") String categoryUuid,
                             @Param("authorUuid") String authorUuid, @Param("keyword") String keyword,
                             @Param("accountUuid") String accountUuid, Pageable pageable);

    @Query(FIELDS + ", p.content as content " + JOINS + " where p.uuid = :postUuid and " + PUBLIC_POST)
    Optional<PostView> findDetail(@Param("postUuid") String postUuid, @Param("accountUuid") String accountUuid);

    interface PostView {
        String getPostUuid();
        String getBoardUuid();
        String getCategoryUuid();
        String getCategoryName();
        String getAuthorUuid();
        String getNickname();
        String getProfileMediaId();
        String getTitle();
        String getContent();
        long getViewCount();
        long getLikeCount();
        long getCommentCount();
        Boolean getLikedByMe();
        LocalDateTime getCreatedAt();
        LocalDateTime getUpdatedAt();

        default PostResponseDto toResponseDto() {
            return PostResponseDto.builder().postUuid(getPostUuid()).boardUuid(getBoardUuid())
                    .categoryUuid(getCategoryUuid()).categoryName(getCategoryName())
                    .authorUuid(getAuthorUuid()).nickname(getNickname()).profileMediaId(getProfileMediaId())
                    .title(getTitle()).content(getContent())
                    .viewCount(getViewCount()).likeCount(getLikeCount())
                    .commentCount(getCommentCount()).likedByMe(getLikedByMe())
                    .createdAt(timestamp(getCreatedAt())).updatedAt(timestamp(getUpdatedAt())).build();
        }

        private static OffsetDateTime timestamp(LocalDateTime localDateTime) {
            return localDateTime == null ? null : localDateTime.atZone(PostDomain.TIME_ZONE).toOffsetDateTime();
        }
    }
}
