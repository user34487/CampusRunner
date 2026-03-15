package com.example.campus.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("task_order")
public class TaskOrder {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String title;
    private String content;
    private String images;
    private Integer price;

    // 核心人员关联 (id)
    private Long publisherId;
    private Long executorId;
    private Long auditorId;

    // 状态: 0待审核, 1待接单, 2进行中, 3待确认, 4已完成, -1审核拒绝, -2已取消
    private Integer status;

    private LocalDateTime createTime;
    private LocalDateTime auditTime;
    private LocalDateTime grabTime;
    private LocalDateTime deliverTime;
    private LocalDateTime cancelTime;
    private LocalDateTime finishTime;

    // 发布者信息
    @TableField(exist = false)
    private String publisherNickname;
    @TableField(exist = false)
    private String publisherAvatar;

    // 接单人信息
    @TableField(exist = false)
    private String executorNickname;
    @TableField(exist = false)
    private String executorAvatar;

    @TableField(exist = false)
    private Boolean isCollected; // 当前用户是否收藏 (true/false/null)
}