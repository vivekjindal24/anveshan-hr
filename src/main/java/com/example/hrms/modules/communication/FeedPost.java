package com.example.hrms.modules.communication;

import com.example.hrms.common.BaseEntity;
import lombok.Getter;
import lombok.Setter;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Getter
@Setter
@Entity
@Table(name = "feed_posts")
public class FeedPost extends BaseEntity {

    @Column(name = "author_id")
    private Long authorId;

    @Column(length = 200)
    private String title;

    @Column(length = 4000)
    private String content;

    @Column(name = "like_count")
    private Integer likeCount = 0;

    @Column(name = "comment_count")
    private Integer commentCount = 0;

    @Column(nullable = false, length = 20)
    private String status = "PUBLISHED";
}
