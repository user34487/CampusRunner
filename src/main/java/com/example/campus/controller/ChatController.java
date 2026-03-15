package com.example.campus.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.campus.common.Result;
import com.example.campus.entity.ChatMsg;
import com.example.campus.service.IChatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/chat")
public class ChatController {

    @Autowired
    private IChatService chatService;

    // 1. 会话列表 (消息首页)
// [修改] 会话列表 (分页)
    @GetMapping("/recent")
    public Result<IPage<ChatMsg>> getRecent(
            @RequestHeader("token") String token,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "20") Integer pageSize) { // 会话列表通常一次拉多点

        Page<ChatMsg> page = new Page<>(pageNum, pageSize);
        return Result.success(chatService.getRecentChats(token, page));
    }

    // 2. 历史记录 (聊天页面进入时调)
    @GetMapping("/history/{targetUserId}")
    public Result<IPage<ChatMsg>> getHistory(
            @RequestHeader("token") String token,
            @PathVariable Long targetUserId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "20") Integer pageSize) { // 聊天记录通常一页多一点

        Page<ChatMsg> page = new Page<>(pageNum, pageSize);
        return Result.success(chatService.getChatHistory(token, targetUserId, page));
    }

    // 3. 标记已读 (点进聊天页面时调)
    @PostMapping("/read/{targetUserId}")
    public Result<?> markRead(@RequestHeader("token") String token, @PathVariable Long targetUserId) {
        chatService.markAsRead(token, targetUserId);
        return Result.success("已标记");
    }

    // [新增] 同步已读状态：获取对方已读的最后一条消息ID
    @GetMapping("/read/last/{targetUserId}")
    public Result<Long> getLastReadId(
            @RequestHeader("token") String token,
            @PathVariable Long targetUserId) {
        return Result.success(chatService.getLastReadMsgId(token, targetUserId));
    }
}