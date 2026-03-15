package com.example.campus.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.example.campus.entity.ChatMsg;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ChatMsgMapper extends BaseMapper<ChatMsg> {

    // [自定义查询] 获取最近联系人列表 (稍微复杂一点的 SQL)
    // 逻辑：分组查询我和每个人最后一条消息
    @Select("SELECT * FROM chat_msg WHERE id IN (" +
            "  SELECT MAX(id) FROM chat_msg " +
            "  WHERE sender_id = #{userId} OR receiver_id = #{userId} " +
            "  GROUP BY LEAST(sender_id, receiver_id), GREATEST(sender_id, receiver_id)" +
            ") ORDER BY create_time DESC")
    IPage<ChatMsg> getRecentChats(IPage<ChatMsg> page, @Param("userId") Long userId);
}