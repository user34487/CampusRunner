package com.example.campus.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.campus.entity.ChatMsg;

public interface IChatService {

    IPage<ChatMsg> getRecentChats(String token, Page<ChatMsg> page);

    // 2. 获取与某个人的历史消息 (分页)
    IPage<ChatMsg> getChatHistory(String token, Long targetUserId, Page<ChatMsg> page);

    // 3. 标记已读 (把我和某人的聊天记录全部设为已读)
    void markAsRead(String token, Long targetUserId);

    Long getLastReadMsgId(String token, Long targetUserId);
}