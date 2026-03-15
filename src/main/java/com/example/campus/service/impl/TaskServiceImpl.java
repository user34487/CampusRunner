package com.example.campus.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.campus.common.util.JwtUtil;
import com.example.campus.entity.Admin;
import com.example.campus.entity.TaskCollection;
import com.example.campus.entity.TaskOrder;
import com.example.campus.entity.User;
import com.example.campus.mapper.AdminMapper;
import com.example.campus.mapper.TaskCollectionMapper;
import com.example.campus.mapper.TaskOrderMapper;
import com.example.campus.mapper.UserMapper;
import com.example.campus.service.ITaskService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class TaskServiceImpl extends ServiceImpl<TaskOrderMapper, TaskOrder> implements ITaskService {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private AdminMapper adminMapper;

    @Autowired
    private TaskCollectionMapper collectionMapper;

    // 发布求助帖
    @Override
    @Transactional // 开启事务：扣钱和发帖必须同时成功，否则回滚
    public void createTask(String token, TaskOrder task) {
        String username = JwtUtil.getUsername(token);

        // 校验发布者
        QueryWrapper<User> userQuery = new QueryWrapper<>();
        userQuery.eq("username", username);
        User user = userMapper.selectOne(userQuery);
        if (user == null) throw new RuntimeException("用户不存在");

        // 校验金币是否足够
        if (user.getCoins() < task.getPrice()) {
            throw new RuntimeException("金币不足");
        }

        // 扣除金币（直接扣除）
        user.setCoins(user.getCoins() - task.getPrice());
        userMapper.updateById(user);

        // 设置初始状态
        task.setPublisherId(user.getId());
        task.setStatus(0); // 待审核
        task.setCreateTime(LocalDateTime.now());

        // 清理无关字段
        task.setExecutorId(null);
        task.setAuditorId(null);
        task.setId(null);

        save(task);
    }

    // 管理员审核
    @Override
    public void auditTask(String token, Long taskId, boolean pass) {
        String adminName = JwtUtil.getUsername(token);
        // 确认是管理员
        if (!"admin".equals(JwtUtil.getUserType(token))) {
            throw new RuntimeException("无权操作");
        }

        QueryWrapper<Admin> q = new QueryWrapper<>();
        q.eq("username", adminName);
        Admin admin = adminMapper.selectOne(q);

        TaskOrder task = getById(taskId);

        if (pass) {
            task.setStatus(1);
        } else {
            task.setStatus(-1);
            // 退款时用 publisherId 查用户退钱
            refundCoins(task.getPublisherId(), task.getPrice());
        }

        task.setAuditorId(admin.getId());
        task.setAuditTime(LocalDateTime.now());
        updateById(task);
    }

    // 用户抢单
    @Override
    @Transactional
    public void grabTask(String token, Long taskId) {
        String username = JwtUtil.getUsername(token);

        // 查接单人 ID
        QueryWrapper<User> query = new QueryWrapper<>();
        query.eq("username", username);
        User executor = userMapper.selectOne(query);

        TaskOrder task = getById(taskId);
        if (task == null) throw new RuntimeException("订单不存在");

        // 比较 ID
        if (task.getPublisherId().equals(executor.getId())) {
            throw new RuntimeException("不能抢自己发的单");
        }

        boolean success = lambdaUpdate()
                .eq(TaskOrder::getId, taskId)
                .eq(TaskOrder::getStatus, 1)
                .set(TaskOrder::getStatus, 2)
                .set(TaskOrder::getExecutorId, executor.getId())
                .set(TaskOrder::getGrabTime, LocalDateTime.now())
                .update();

        if (!success) throw new RuntimeException("手慢了");
    }

    // 接单人提交完成
    @Override
    public void completeTask(String token, Long taskId) {
        String username = JwtUtil.getUsername(token);

        // 查当前用户 ID
        QueryWrapper<User> uq = new QueryWrapper<>();
        uq.eq("username", username);
        User currentUser = userMapper.selectOne(uq);
        if (currentUser == null) throw new RuntimeException("用户不存在");

        TaskOrder task = getById(taskId);
        if (task == null) throw new RuntimeException("订单不存在");

        // 鉴权：比对 executorId
        if (!currentUser.getId().equals(task.getExecutorId())) {
            throw new RuntimeException("这不是你接的单");
        }

        // 状态校验
        if (task.getStatus() != 2) throw new RuntimeException("订单状态错误");

        // 执行送达
        task.setStatus(3); // 待确认
        task.setDeliverTime(LocalDateTime.now()); // 记录时间
        updateById(task);
    }

    // 发布者确认收货 (结算)
    @Override
    @Transactional
    public void confirmTask(String token, Long taskId) {
        String username = JwtUtil.getUsername(token);

        // 查当前用户 ID
        QueryWrapper<User> uq = new QueryWrapper<>();
        uq.eq("username", username);
        User currentUser = userMapper.selectOne(uq);
        if (currentUser == null) throw new RuntimeException("用户不存在");

        TaskOrder task = getById(taskId);
        if (task == null) throw new RuntimeException("订单不存在");

        // 鉴权：比对 publisherId
        if (!currentUser.getId().equals(task.getPublisherId())) {
            throw new RuntimeException("你不是发布者");
        }

        // 状态校验
        if (task.getStatus() != 3) throw new RuntimeException("订单状态错误");

        // 执行完成
        task.setStatus(4); // 已完成
        task.setFinishTime(LocalDateTime.now()); // 记录时间
        updateById(task);

        // 给接单人加钱 (通过 executorId 查用户)
        if (task.getExecutorId() != null) {
            User executor = userMapper.selectById(task.getExecutorId());
            if (executor != null) {
                // 加钱 (注意用 Integer 加法)
                executor.setCoins(executor.getCoins() + task.getPrice());
                userMapper.updateById(executor);
            }
        }
    }

    // 取消订单
    // 用户取消
    @Override
    @Transactional
    public void cancelTask(String token, Long taskId) {
        // 1. 获取当前用户 ID
        String username = JwtUtil.getUsername(token);
        QueryWrapper<User> query = new QueryWrapper<>();
        query.eq("username", username);
        User currentUser = userMapper.selectOne(query);

        if (currentUser == null) throw new RuntimeException("用户不存在");

        // 2. 查订单
        TaskOrder task = getById(taskId);
        if (task == null) throw new RuntimeException("订单不存在");

        // 3. 鉴权：对比 ID
        if (!task.getPublisherId().equals(currentUser.getId())) {
            throw new RuntimeException("无权操作");
        }

        // 4. 状态校验
        if (task.getStatus() != 0 && task.getStatus() != 1) {
            throw new RuntimeException("当前状态不可取消");
        }

        // 5. 执行取消
        task.setStatus(-2);
        task.setCancelTime(LocalDateTime.now());
        updateById(task);

        // 6. 退款 (传 ID)
        refundCoins(task.getPublisherId(), task.getPrice());

        // 3. [新增] 清理收藏记录
        // 删除 task_collection 表里 task_id = taskId 的所有记录
        QueryWrapper<TaskCollection> collectionQuery = new QueryWrapper<>();
        collectionQuery.eq("task_id", taskId);
        collectionMapper.delete(collectionQuery);
    }

    // 管理员强制取消
    @Override
    @Transactional
    public void adminForceCancel(String token, Long taskId) {
        // 1. 鉴权 (保持不变，只检查 Token 类型)
        String userType = JwtUtil.getUserType(token);
        if (!"admin".equals(userType)) throw new RuntimeException("无权操作");

        TaskOrder task = getById(taskId);
        if (task == null) throw new RuntimeException("订单不存在");

        // 2. 状态检查
        if (task.getStatus() == -2) throw new RuntimeException("订单早已取消");

        // 1. 判断是否需要退款
        // 只有未完成状态(0, 1, 2, 3)才退款
        // 已完成(4)不退款
        if (task.getStatus() != 4) {
            refundCoins(task.getPublisherId(), task.getPrice());
        }

        // 2. 更新状态
        task.setStatus(-2);
        task.setCancelTime(LocalDateTime.now());
        updateById(task);

        // 3. [新增] 清理收藏记录
        QueryWrapper<TaskCollection> collectionQuery = new QueryWrapper<>();
        collectionQuery.eq("task_id", taskId);
        collectionMapper.delete(collectionQuery);
    }

    // 首页大厅
    @Override
    public IPage<TaskOrder> getHomePageList(String token, Page<TaskOrder> page, String keyword) {
        String username = JwtUtil.getUsername(token); // 当前用户
        QueryWrapper<User> uq = new QueryWrapper<>();
        uq.eq("username", username);
        User user = userMapper.selectOne(uq);

        QueryWrapper<TaskOrder> query = new QueryWrapper<>();
        // 状态必须是 1 (待接单)
        query.eq("status", 1);

        // 剔除自己发的单 (不需要看到自己的)
        query.ne("publisher_id", user.getId());

        // 关键词搜索 (标题或内容包含关键字)
        if (StringUtils.hasText(keyword)) {
            query.and(wrapper -> wrapper.like("title", keyword).or().like("content", keyword));
        }

        // 随机排序
        query.last("ORDER BY RAND()");

        IPage<TaskOrder> result = page(page, query);

        handleTaskResult(result.getRecords(), token);
        return result;
    }

    // 我的发布
    @Override
    public IPage<TaskOrder> getMyPublishedList(String token, Page<TaskOrder> page, Integer status) {
        String username = JwtUtil.getUsername(token);
        User user = userMapper.selectOne(new QueryWrapper<User>().eq("username", username));

        QueryWrapper<TaskOrder> query = new QueryWrapper<>();
        query.eq("publisher_id", user.getId());

        if (status != null) query.eq("status", status);

        // 应用通用排序逻辑
        applySortLogic(query, status);

        IPage<TaskOrder> result = page(page, query);
        handleTaskResult(result.getRecords(), token);
        return result;
    }

    // 我的接单
    @Override
    public IPage<TaskOrder> getMyGrabbedList(String token, Page<TaskOrder> page, Integer status) {
        String username = JwtUtil.getUsername(token);
        User user = userMapper.selectOne(new QueryWrapper<User>().eq("username", username));

        QueryWrapper<TaskOrder> query = new QueryWrapper<>();
        query.eq("executor_id", user.getId());

        if (status != null) query.eq("status", status);
        applySortLogic(query, null);

        IPage<TaskOrder> result = page(page, query);
        handleTaskResult(result.getRecords(), token);
        return result;
    }

    // 他人主页
    @Override
    public IPage<TaskOrder> getUserProfileList(String token, Page<TaskOrder> page, Long targetUserId) {
        QueryWrapper<TaskOrder> query = new QueryWrapper<>();
        query.eq("publisher_id", targetUserId); // ID
        query.in("status", 1, 4);
        query.orderByDesc("create_time");

        IPage<TaskOrder> result = page(page, query);
        handleTaskResult(result.getRecords(), token);
        return result;
    }

    // 管理员大厅
    @Override
    public IPage<TaskOrder> getAdminTaskList(String token, Page<TaskOrder> page,
                                             Integer status,
                                             Long userId,     // 精确查ID
                                             String roleType) // "publisher" 或 "executor"，可空
    {
        // 1. 鉴权
        if (!"admin".equals(JwtUtil.getUserType(token))) {
            throw new RuntimeException("无权操作");
        }

        QueryWrapper<TaskOrder> query = new QueryWrapper<>();

        // 2. 状态筛选
        if (status != null) {
            query.eq("status", status);
        }

        // 3. 用户筛选 (基于 roleType)
        if (userId != null) {
            if ("publisher".equalsIgnoreCase(roleType)) {
                // 只查他发布的
                query.eq("publisher_id", userId);
            } else if ("executor".equalsIgnoreCase(roleType)) {
                // 只查他接单的
                query.eq("executor_id", userId);
            } else {
                // 不传 roleType -> 查他参与的所有 (发布 OR 接单)
                query.and(w -> w.eq("publisher_id", userId).or().eq("executor_id", userId));
            }
        }

        // 4. 排序逻辑
        if (status != null) {
            // 指定状态 -> 按该状态时间倒序 (调用之前的辅助方法)
            query.orderByDesc(getTimeColumnByStatus(status));
        } else {
            // 未指定状态 -> 统一按发布时间倒序 (最简单)
            query.orderByDesc("create_time");
        }

        IPage<TaskOrder> result = page(page, query);

        // 5. 脱敏
        handleTaskResult(result.getRecords(), token);

        return result;
    }

    @Override
    public TaskOrder getTaskDetail(String token, Long taskId) {
        TaskOrder task = getById(taskId);
        if (task == null) throw new RuntimeException("订单不存在");

        // 构造单元素列表
        List<TaskOrder> list = new ArrayList<>();
        list.add(task);

        handleTaskResult(list, token);

        return list.get(0);
    }

    @Override
    public void collectTask(String token, Long taskId) {
        String username = JwtUtil.getUsername(token);
        // 查用户ID
        User user = userMapper.selectOne(new QueryWrapper<User>().eq("username", username));

        // 查重
        QueryWrapper<TaskCollection> query = new QueryWrapper<>();
        query.eq("user_id", user.getId());
        query.eq("task_id", taskId);
        if (collectionMapper.selectCount(query) > 0) {
            throw new RuntimeException("已收藏过");
        }

        TaskCollection c = new TaskCollection();
        c.setUserId(user.getId());
        c.setTaskId(taskId);
        c.setCreateTime(LocalDateTime.now());
        collectionMapper.insert(c);
    }

    @Override
    public void uncollectTask(String token, Long taskId) {
        String username = JwtUtil.getUsername(token);
        User user = userMapper.selectOne(new QueryWrapper<User>().eq("username", username));

        QueryWrapper<TaskCollection> query = new QueryWrapper<>();
        query.eq("user_id", user.getId());
        query.eq("task_id", taskId);
        collectionMapper.delete(query);
    }

    @Override
    public IPage<TaskOrder> getMyCollectedList(String token, Page<TaskOrder> page) {
        String username = JwtUtil.getUsername(token);
        User user = userMapper.selectOne(new QueryWrapper<User>().eq("username", username));

        // 1. 查收藏表
        QueryWrapper<TaskCollection> cQuery = new QueryWrapper<>();
        cQuery.eq("user_id", user.getId());
        cQuery.orderByDesc("create_time");
        List<TaskCollection> collections = collectionMapper.selectList(cQuery);

        if (collections.isEmpty()) return new Page<>();

        // 2. 拿到 ID 列表
        List<Long> taskIds = collections.stream().map(TaskCollection::getTaskId).collect(Collectors.toList());

        // 3. 查订单详情
        QueryWrapper<TaskOrder> query = new QueryWrapper<>();
        query.in("id", taskIds);

        // 这里的排序稍微复杂，MyBatis-Plus 的 in 查询不保证顺序
        // 简单做法：查出来再在内存里排一下，或者不管它
        // 这里为了简单，直接查出来

        IPage<TaskOrder> result = page(page, query);

        // 4. 脱敏与填充
        handleTaskResult(result.getRecords(), token);

        // 5. 强制设为 true (因为是在收藏列表里)
        for (TaskOrder t : result.getRecords()) {
            t.setIsCollected(true);
        }

        return result;
    }

    // [新增] 他人主页 - 接单记录
    @Override
    public IPage<TaskOrder> getUserGrabbedProfileList(String token, Page<TaskOrder> page, Long targetUserId) {
        QueryWrapper<TaskOrder> query = new QueryWrapper<>();

        // 1. 必须是目标用户接的单
        query.eq("executor_id", targetUserId); // ID

        // 2. 隐私过滤：只展示 已完成(4) 的单子
        // 接单记录不像发布记录，进行中的单子通常不公开，避免被人肉定位
        query.eq("status", 4);

        // 3. 排序：按完成时间倒序 (或者接单时间)
        query.orderByDesc("finish_time");

        IPage<TaskOrder> result = page(page, query);

        // 4. 脱敏与填充 (复用之前的逻辑)
        handleTaskResult(result.getRecords(), token);

        return result;
    }

    // 退款
    private void refundCoins(Long userId, Integer amount) {
        User user = userMapper.selectById(userId);

        if (user != null) {
            user.setCoins(user.getCoins() + amount);
            userMapper.updateById(user);
        }
    }

    private void handleTaskResult(List<TaskOrder> list, String viewerToken) {
        if (list == null || list.isEmpty()) return;

        // 判断查看者是不是管理员
        boolean isAdmin = false;
        if (StringUtils.hasText(viewerToken)) {
            isAdmin = "admin".equals(JwtUtil.getUserType(viewerToken));
        }

        User viewer = null;
        boolean isUser = false;
        // 判断查看者身份
        if (StringUtils.hasText(viewerToken)) {
            String type = JwtUtil.getUserType(viewerToken);
            String username = JwtUtil.getUsername(viewerToken);

            if ("user".equals(type)) {
                isUser = true;
                viewer = userMapper.selectOne(new QueryWrapper<User>().eq("username", username));
            }
        }

        for (TaskOrder task : list) {
            // 1. 填充发布者 (用 ID 查)
            if (task.getPublisherId() != null) {
                User p = userMapper.selectById(task.getPublisherId());
                if (p != null) {
                    task.setPublisherNickname(p.getNickname());
                    task.setPublisherAvatar(p.getAvatar());
                }
            }

            // 2. 填充接单人 (用 ID 查)
            if (task.getExecutorId() != null) {
                User e = userMapper.selectById(task.getExecutorId());
                if (e != null) {
                    task.setExecutorNickname(e.getNickname());
                    task.setExecutorAvatar(e.getAvatar());
                }
            }

            // 3. 隐私脱敏 (审核员ID)
            // 只有管理员能看到 audit_id，普通用户看到 null
            if (!isAdmin) {
                task.setAuditorId(null);
            }

            // === 新增：isCollected 填充 ===
            if (isUser && viewer != null) {
                // 如果是自己的单子 -> false
                if (viewer.getId().equals(task.getPublisherId())) {
                    task.setIsCollected(false);
                } else {
                    // 查询是否收藏
                    QueryWrapper<TaskCollection> q = new QueryWrapper<>();
                    q.eq("user_id", viewer.getId());
                    q.eq("task_id", task.getId());
                    task.setIsCollected(collectionMapper.selectCount(q) > 0);
                }
            } else {
                // 管理员或未登录 -> null
                task.setIsCollected(null);
            }
        }
    }

    // [辅助方法] 获取状态对应的时间字段名
    private String getTimeColumnByStatus(Integer status) {
        if (status == null) return "create_time";
        switch (status) {
            case 0:
                return "create_time";
            case 1:
                return "audit_time";
            case 2:
                return "grab_time";
            case 3:
                return "deliver_time";
            case 4:
                return "finish_time";
            case -1:
                return "audit_time"; // 拒绝时间
            case -2:
                return "cancel_time";
            default:
                return "create_time";
        }
    }

    // [辅助方法] 生成通用的复杂排序 SQL
    // 如果 status 不为空 -> 按该状态时间倒序
    // 如果 status 为空 -> 按自定义状态顺序 + 各自时间倒序
    private void applySortLogic(QueryWrapper<TaskOrder> query, Integer status) {
        if (status != null) {
            // 简单情况：指定了状态，就按那个状态的时间排
            query.orderByDesc(getTimeColumnByStatus(status));
        } else {
            // 复杂情况：自定义排序
            // 注意：SQL 拼接要注意空格
            String sql = "ORDER BY FIELD(status, 0, 1, 2, 3, 4, -1, -2), " +
                    "CASE status " +
                    "WHEN 0 THEN create_time " +
                    "WHEN 1 THEN audit_time " +
                    "WHEN 2 THEN grab_time " +
                    "WHEN 3 THEN deliver_time " +
                    "WHEN 4 THEN finish_time " +
                    "WHEN -1 THEN audit_time " +
                    "WHEN -2 THEN cancel_time " +
                    "ELSE create_time END DESC";
            query.last(sql);
        }
    }
}