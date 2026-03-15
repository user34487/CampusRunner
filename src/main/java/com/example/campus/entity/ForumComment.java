package com.example.campus.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("forum_comment")
public class ForumComment {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long postId;
    private Long userId;
    private String content;
    private LocalDateTime createTime;

    // === 影子字段：评论人的头像昵称 ===
    @TableField(exist = false)
    private String userNickname;
    @TableField(exist = false)
    private String userAvatar;

    // [新增] 权限标识字段
    @TableField(exist = false)
    private Boolean isMe;      // 是否当前用户发布的 (用于显示删除按钮)

    @TableField(exist = false)
    private Boolean isOwner;   // 是否帖主发布的 (用于显示"楼主"标识)
}