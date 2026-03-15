package com.example.campus.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.example.campus.entity.TaskOrder;

public interface ITaskService extends IService<TaskOrder> {

    // [用户] 发布求助帖
    void createTask(String token, TaskOrder task);

    // [管理员] 审核帖子
    // pass: true通过, false拒绝
    void auditTask(String token, Long taskId, boolean pass);

    // [用户] 抢单 (并发核心)
    void grabTask(String token, Long taskId);

    // [用户/接单人] 提交完成 (我已送达)
    void completeTask(String token, Long taskId);

    // [用户/发布者] 确认收货 (订单结束，结算金币)
    void confirmTask(String token, Long taskId);

    // [用户] 取消订单 (仅限未接单状态)
    void cancelTask(String token, Long taskId);

    // [新增] 管理员强制取消
    void adminForceCancel(String token, Long taskId);

    // [新增] 首页大厅 (分页 + 搜索 + 剔除自己 + 随机)
    IPage<TaskOrder> getHomePageList(String token, Page<TaskOrder> page, String keyword);

    // [新增] 我的发布 (分页 + 搜索 + 状态过滤)
    IPage<TaskOrder> getMyPublishedList(String token, Page<TaskOrder> page, Integer status);

    // [新增] 我的接单 (分页 + 搜索)
    IPage<TaskOrder> getMyGrabbedList(String token, Page<TaskOrder> page, Integer status);

    // [新增] 他人主页 (分页 + 隐私过滤)
    IPage<TaskOrder> getUserProfileList(String token, Page<TaskOrder> page, Long targetUserId);

    // [新增] 管理员大厅 (分页 + 全能搜索)
    IPage<TaskOrder> getAdminTaskList(String token, Page<TaskOrder> page, Integer status, Long id, String roleType);

    // 通过订单id来查
    TaskOrder getTaskDetail(String token, Long taskId);

    // 收藏订单
    void collectTask(String token, Long taskId);

    // 取消收藏
    void uncollectTask(String token, Long taskId);

    // 查询收藏列表
    IPage<TaskOrder> getMyCollectedList(String token, Page<TaskOrder> page);

    // [新增] 他人主页 - 接单记录 (只展示已完成的)
    IPage<TaskOrder> getUserGrabbedProfileList(String token, Page<TaskOrder> page, Long targetUserId);
}