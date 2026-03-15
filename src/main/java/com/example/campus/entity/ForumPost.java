package com.example.campus.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("forum_post")
public class ForumPost {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String title;
    private String content;
    private String media; // 图片/视频 URL

    private Long publisherId;
    private Long auditorId;

    private Integer status; // 0待审, 1已发, -1拒, -2下架

    // === 新增：统计数据 ===
    private Integer viewCount;
    private Integer likeCount;
    private Integer collectCount;
    private Integer commentCount;

    private LocalDateTime createTime;
    private LocalDateTime auditTime;
    // [新增] 下架时间 (用户删帖 或 管理员强删)
    private LocalDateTime removeTime;

    // === 影子字段 (前端展示用) ===
    @TableField(exist = false)
    private String publisherNickname;
    @TableField(exist = false)
    private String publisherAvatar;

    @TableField(exist = false)
    private Boolean isCollected; // 是否收藏

    @TableField(exist = false)
    private Boolean isLiked;     // 是否点赞
}