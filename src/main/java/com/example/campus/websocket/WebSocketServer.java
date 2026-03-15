package com.example.campus.websocket;

import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.example.campus.common.util.JwtUtil;
import com.example.campus.entity.ChatMsg;
import com.example.campus.entity.User;
import com.example.campus.mapper.ChatMsgMapper;
import com.example.campus.mapper.UserMapper;
import jakarta.websocket.OnClose;
import jakarta.websocket.OnMessage;
import jakarta.websocket.OnOpen;
import jakarta.websocket.OnError;
import jakarta.websocket.server.PathParam;
import jakarta.websocket.server.ServerEndpoint;
import jakarta.websocket.Session;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * WebSocket 服务端
 * 客户端连接地址: ws://ip:8080/ws/{token}
 */
@ServerEndpoint("/ws/{token}")
@Component
public class WebSocketServer {

    // 静态变量，用来记录当前在线连接数
    // Key: userId, Value: Session
    private static final Map<Long, Session> sessionMap = new ConcurrentHashMap<>();

    // 解决无法注入 Bean 的问题
    private static ChatMsgMapper chatMsgMapper;

    @Autowired
    public void setChatMsgMapper(ChatMsgMapper chatMsgMapper) {
        WebSocketServer.chatMsgMapper = chatMsgMapper;
    }

    private static UserMapper userMapper;

    @Autowired
    public void setUserMapper(UserMapper userMapper) {
        WebSocketServer.userMapper = userMapper;
    }

    // 与某个客户端的连接会话
    private Session session;
    // 当前连接的用户ID
    private Long userId;

    /**
     * 连接建立成功调用的方法
     */
    @OnOpen
    public void onOpen(Session session, @PathParam("token") String token) {
        this.session = session;

        // 1. 鉴权：解析 Token 获取 userId
        Long uid = JwtUtil.getUserId(token);

        if (uid == null) {
            try {
                session.close(); // Token 无效，关闭连接
            } catch (IOException e) {

            }
            return;
        }

        this.userId = uid;
        sessionMap.put(userId, session);
        System.out.println("WebSocket用户上线: " + userId);

        // === 拉取并推送离线消息 ===
        pushOfflineMessages(userId, session);
    }

    /**
     * 连接关闭调用的方法
     */
    @OnClose
    public void onClose() {
        if (userId != null) {
            sessionMap.remove(userId);
            System.out.println("WebSocket用户下线: " + userId);
        }
    }

    /**
     * 收到客户端消息后调用的方法
     * 客户端发送的 JSON 格式:
     * {
     * "receiverId": 1002,
     * "content": "你好",
     * "type": 0
     * }
     */
    @OnMessage
    public void onMessage(String message, Session session) {
        ChatMsg msg = null;
        try {
            msg = JSON.parseObject(message, ChatMsg.class);

            // 强制覆盖关键信息
            msg.setSenderId(this.userId);
            msg.setCreateTime(LocalDateTime.now()); // 以后端时间为准
            msg.setIsRead(0);

            // 尝试存库
            try {
                chatMsgMapper.insert(msg);

                // === 插入成功 (第一次发送) ===

                fillSenderInfo(msg);
                String msgJson = JSON.toJSONString(msg);
                System.out.println(msgJson);

                // A. 发回执给发送者 (原样返回 msg，里面有了后端生成的 id 和 createTime)
                session.getBasicRemote().sendText(msgJson);

                // B. 转发给接收者
                Session receiverSession = sessionMap.get(msg.getReceiverId());
                if (receiverSession != null && receiverSession.isOpen()) {
                    receiverSession.getBasicRemote().sendText(msgJson);
                }

            } catch (org.springframework.dao.DuplicateKeyException e) {
                // === 插入失败 (检测到 UUID 重复，说明是重试消息) ===
                System.out.println("收到重试消息，UUID: " + msg.getUuid());

                // A. 查出旧消息 (为了拿到正确的 createTime 和 id)
                QueryWrapper<ChatMsg> query = new QueryWrapper<>();
                query.eq("uuid", msg.getUuid());
                ChatMsg oldMsg = chatMsgMapper.selectOne(query);

                // B. 补发回执给发送者 (告诉他：别重试了，早就成功了)
                if (oldMsg != null) {
                    fillSenderInfo(oldMsg);
                    session.getBasicRemote().sendText(JSON.toJSONString(oldMsg));
                }

                // C. 绝对不要再次转发给接收者！(防止接收者看到两条)
            }

        } catch (Exception e) {
            e.printStackTrace();
            // (可选) 发送一个 type=-1 的错误包给前端，告诉它服务器挂了
        }
    }

    @OnError
    public void onError(Session session, Throwable error) {
        error.printStackTrace();
    }

    /**
     * [新增] 发送已读回执
     * @param targetUserId 通知目标 (原来的发送者)
     * @param whoReadId 谁读了消息 (原来的接收者)
     */
    public static void sendReadNotification(Long targetUserId, Long whoReadId) {
        Session session = sessionMap.get(targetUserId);
        if (session != null && session.isOpen()) {
            try {
                // 构造一个特殊的 ChatMsg
                ChatMsg receipt = new ChatMsg();
                receipt.setType(10); // 10 代表 "已读回执"
                receipt.setSenderId(whoReadId); // 告诉目标：这个人读了你的消息
                receipt.setReceiverId(targetUserId);
                receipt.setContent("已读通知"); // 内容不重要，前端只看类型
                receipt.setCreateTime(LocalDateTime.now());

                session.getBasicRemote().sendText(JSON.toJSONString(receipt));
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    // [新增] 辅助方法：推送离线消息
    private void pushOfflineMessages(Long userId, Session session) {
        // 1. 查询发给我的、未读的消息
        // 这里需要用到 QueryWrapper，但 WebSocketServer 不是 Spring Bean，不能直接 new QueryWrapper
        // 建议在 ChatMsgMapper 里写 SQL，或者用之前注入的静态 mapper

        // 简单方式：用 mapper 查
        // 注意：这里可能需要引入 MyBatis-Plus 的 Wrappers 工具类，或者直接写 SQL
        // 假设我们用 Wrapper:
        try {
            // 需要 import com.baomidou.mybatisplus.core.toolkit.Wrappers;
            java.util.List<ChatMsg> offlineMsgs = chatMsgMapper.selectList(
                    com.baomidou.mybatisplus.core.toolkit.Wrappers.<ChatMsg>lambdaQuery()
                            .eq(ChatMsg::getReceiverId, userId)
                            .eq(ChatMsg::getIsRead, 0)
                            .orderByAsc(ChatMsg::getCreateTime) // 按时间正序推，保证顺序对
            );

            if (offlineMsgs != null && !offlineMsgs.isEmpty()) {
                System.out.println("用户 " + userId + " 有 " + offlineMsgs.size() + " 条离线消息");

                for (ChatMsg msg : offlineMsgs) {
                    fillSenderInfo(msg);
                    // 逐条推送
                    session.getBasicRemote().sendText(JSON.toJSONString(msg));

                    // 注意：这里不要自动设为已读！
                    // 保持 is_read=0，直到用户在前端点开聊天窗口，调用 /chat/read/{id} 接口
                    // 这样用户在列表页才能看到“未读红点”
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            System.err.println("推送离线消息失败");
        }
    }

    /**
     * 填充发送者信息 (头像、昵称)
     */
    private void fillSenderInfo(ChatMsg msg) {
        if (msg.getSenderId() != null) {
            // 这里为了性能，可以用简单缓存，毕设直接查库即可
            User sender = userMapper.selectById(msg.getSenderId());
            if (sender != null) {
                msg.setSenderNickname(sender.getNickname());
                msg.setSenderAvatar(sender.getAvatar());
            }
        }
    }
}