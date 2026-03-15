package com.example.campus.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.campus.common.util.JwtUtil;
import com.example.campus.entity.ChatMsg;
import com.example.campus.entity.User;
import com.example.campus.mapper.ChatMsgMapper;
import com.example.campus.mapper.UserMapper;
import com.example.campus.service.IChatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class ChatServiceImpl implements IChatService {

    @Autowired
    private ChatMsgMapper chatMsgMapper;
    @Autowired
    private UserMapper userMapper;

    // 1. 会话列表 (不分页，直接查所有联系人，取最新一条)
    @Override
    public IPage<ChatMsg> getRecentChats(String token, Page<ChatMsg> page) {
        Long myId = JwtUtil.getUserId(token);

        // 传入 page 对象，MyBatis-Plus 会自动分页
        IPage<ChatMsg> result = chatMsgMapper.getRecentChats(page, myId);

        // 填充对方信息
        for (ChatMsg msg : result.getRecords()) {
            Long targetId = msg.getSenderId().equals(myId) ? msg.getReceiverId() : msg.getSenderId();
            User target = userMapper.selectById(targetId);
            if (target != null) {
                msg.setSenderNickname(target.getNickname());
                msg.setSenderAvatar(target.getAvatar());
            }
        }
        return result;
    }

    // 2. 历史消息 (分页)
    @Override
    public IPage<ChatMsg> getChatHistory(String token, Long targetUserId, Page<ChatMsg> page) {
        Long myId = JwtUtil.getUserId(token);

        QueryWrapper<ChatMsg> query = new QueryWrapper<>();
        // 查 (我是发送者 AND 他是接收者) OR (他是发送者 AND 我是接收者)
        query.and(w -> w
                .nested(i -> i.eq("sender_id", myId).eq("receiver_id", targetUserId))
                .or()
                .nested(i -> i.eq("sender_id", targetUserId).eq("receiver_id", myId))
        );

        // 排序：按时间倒序 (这样第一页是最新的消息)
        query.orderByDesc("create_time");

        return chatMsgMapper.selectPage(page, query);
    }

    // 3. 标记已读
    @Override
    public void markAsRead(String token, Long targetUserId) {
        Long myId = JwtUtil.getUserId(token);

        UpdateWrapper<ChatMsg> update = new UpdateWrapper<>();
        // 条件：他是发送者，我是接收者，且未读
        update.eq("sender_id", targetUserId)
                .eq("receiver_id", myId)
                .eq("is_read", 0)
                .set("is_read", 1); // 更新为已读

        boolean success = chatMsgMapper.update(null, update) > 0;

        // [新增] 如果确实有更新操作，且成功了，就通知对方
        if (success) {
            // 通知 targetUserId (他)：myId (我) 读了消息
            // 这里的静态方法调用需要引用 WebSocketServer 类
            com.example.campus.websocket.WebSocketServer.sendReadNotification(targetUserId, myId);
        }
    }

    // [新增] 获取对方已读的最后一条消息ID
    public Long getLastReadMsgId(String token, Long targetUserId) {
        Long myId = JwtUtil.getUserId(token);

        // 查询：我是发送者，他是接收者，且他已经读了(is_read=1)的 最新一条消息
        QueryWrapper<ChatMsg> query = new QueryWrapper<>();
        query.eq("sender_id", myId)
                .eq("receiver_id", targetUserId)
                .eq("is_read", 1)
                .orderByDesc("id") // 按ID倒序
                .last("LIMIT 1");  // 只取第一条

        ChatMsg lastReadMsg = chatMsgMapper.selectOne(query);

        // 如果有，返回这条消息的后端 ID；如果没有，返回 -1
        return lastReadMsg != null ? lastReadMsg.getId() : -1L;
    }
}