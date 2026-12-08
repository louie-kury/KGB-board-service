package com.louiekury.board.post.adapter.out.mysql.entity;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PostCreationSnapshot {
    private String title;
    private String content;
    private String category;
    private String nickname;
}
