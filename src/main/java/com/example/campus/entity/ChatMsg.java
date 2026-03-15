package com.example.campus.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("chat_msg")
public class ChatMsg {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String uuid;

    private Long senderId;
    private Long receiverId;

    /**
     * 内容：
     * type=0: 纯文本
     * type=1: 图片URL (/files/chat/img.jpg)
     * type=2: 语音URL (/files/chat/voice.mp3)
     * type=3: 视频URL (/files/chat/video.mp4)
     * type=4: 位置JSON字符串 (例如: {"lat":39.9,"lng":116.4,"addr":"xx小区"})
     */
    private String content;
    /**
     * 类型: 0-文字, 1-图片, 2-视频, 3-语音, 4-位置
     */
    private Integer type;

    private Integer isRead;

    @com.alibaba.fastjson.annotation.JSONField(format = "yyyy-MM-dd HH:mm:ss") // FastJSON 用这个
    @com.fasterxml.jackson.annotation.JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss") // Jackson 用这个 (HTTP接口
    private LocalDateTime createTime;

    // === 影子字段：发送者头像昵称 (列表展示用) ===
    @TableField(exist = false)
    private String senderNickname;
    @TableField(exist = false)
    private String senderAvatar;
}