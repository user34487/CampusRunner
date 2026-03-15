package com.example.campus.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.campus.common.util.JwtUtil;
import com.example.campus.entity.*;
import com.example.campus.mapper.*;
import com.example.campus.service.IForumService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ForumServiceImpl extends ServiceImpl<ForumPostMapper, ForumPost> implements IForumService {

    @Autowired
    private UserMapper userMapper;
    @Autowired
    private AdminMapper adminMapper;
    @Autowired
    private ForumCollectionMapper collectionMapper;
    @Autowired
    private ForumLikeMapper likeMapper;
    @Autowired
    private ForumCommentMapper commentMapper;

    // 1. 发布帖子
    @Override
    public void createPost(String token, ForumPost post) {
        String username = JwtUtil.getUsername(token);
        User user = userMapper.selectOne(new QueryWrapper<User>().eq("username", username));

        if (user == null) throw new RuntimeException("用户不存在");

        post.setPublisherId(user.getId());
        post.setStatus(0); // 待审核
        post.setCreateTime(LocalDateTime.now());

        // 初始化统计数据
        post.setViewCount(0);
        post.setLikeCount(0);
        post.setCommentCount(0);

        // 清理无关字段
        post.setAuditorId(null);
        post.setAuditTime(null);
        post.setRemoveTime(null);

        save(post);
    }

    // 2. 审核帖子
    @Override
    public void auditPost(String token, Long postId, boolean pass) {
        String adminName = JwtUtil.getUsername(token);
        if (!"admin".equals(JwtUtil.getUserType(token))) throw new RuntimeException("无权操作");

        Admin admin = adminMapper.selectOne(new QueryWrapper<Admin>().eq("username", adminName));

        ForumPost post = getById(postId);
        if (post == null) throw new RuntimeException("帖子不存在");

        if (pass) {
            post.setStatus(1); // 通过 -> 已发布
        } else {
            post.setStatus(-1); // 拒绝
        }

        post.setAuditorId(admin.getId());
        post.setAuditTime(LocalDateTime.now());
        updateById(post);
    }

    // 3. 强制下架
    @Override
    public void forceDeletePost(String token, Long postId) {
        if (!"admin".equals(JwtUtil.getUserType(token))) throw new RuntimeException("无权操作");

        ForumPost post = getById(postId);
        if (post == null) throw new RuntimeException("帖子不存在");

        post.setStatus(-2); // 下架状态
        post.setRemoveTime(LocalDateTime.now());
        updateById(post);

        // [新增] 清理收藏记录
        QueryWrapper<ForumCollection> q = new QueryWrapper<>();
        q.eq("post_id", postId);
        collectionMapper.delete(q);

        // 2. [新增] 清理点赞
        QueryWrapper<ForumLike> qLike = new QueryWrapper<>();
        qLike.eq("post_id", postId);
        likeMapper.delete(qLike);

        // 3. [新增] 清理所有评论
        QueryWrapper<ForumComment> qComment = new QueryWrapper<>();
        qComment.eq("post_id", postId);
        commentMapper.delete(qComment);
    }

    // 4. 删除自己的帖子
    @Override
    public void deleteMyPost(String token, Long postId) {
        String username = JwtUtil.getUsername(token);
        User user = userMapper.selectOne(new QueryWrapper<User>().eq("username", username));

        ForumPost post = getById(postId);
        if (post == null) throw new RuntimeException("帖子不存在");

        if (!post.getPublisherId().equals(user.getId())) throw new RuntimeException("无权操作");

        post.setStatus(-2); // 软删除
        post.setRemoveTime(LocalDateTime.now());
        updateById(post);

        // [新增] 清理收藏记录
        QueryWrapper<ForumCollection> q = new QueryWrapper<>();
        q.eq("post_id", postId);
        collectionMapper.delete(q);

        // 2. [新增] 清理点赞
        QueryWrapper<ForumLike> qLike = new QueryWrapper<>();
        qLike.eq("post_id", postId);
        likeMapper.delete(qLike);

        // 3. [新增] 清理所有评论
        QueryWrapper<ForumComment> qComment = new QueryWrapper<>();
        qComment.eq("post_id", postId);
        commentMapper.delete(qComment);
    }

    // 5. 获取详情 (浏览量+1)
    @Override
    public ForumPost getPostDetail(String token, Long postId) {
        String username = JwtUtil.getUsername(token);
        String type = JwtUtil.getUserType(token);
        User user = userMapper.selectOne(new QueryWrapper<User>().eq("username", username));

        ForumPost post = getById(postId);
        if (post == null) throw new RuntimeException("帖子不存在");

        // 只有普通用户看才 + 1，管理员看是审核，不加，发布者自己看也不加
        if ("user".equals(type) && !post.getPublisherId().equals(user.getId())) {
            post.setViewCount(post.getViewCount() + 1);
            updateById(post); // 更新数据库
        }

        // 脱敏处理
        handlePostResult(Collections.singletonList(post), token);

        return post;
    }

    // 6. 首页广场列表
    @Override
    public IPage<ForumPost> getSquareList(String token, Page<ForumPost> page, String keyword) {
        String username = JwtUtil.getUsername(token);
        User user = userMapper.selectOne(new QueryWrapper<User>().eq("username", username));
        QueryWrapper<ForumPost> query = new QueryWrapper<>();

        // 只看已发布(1)
        query.eq("status", 1);

        // 2. [新增] 剔除自己发的帖子
        if (user != null) {
            query.ne("publisher_id", user.getId());
        }

        // 3. [新增] 关键词搜索
        if (StringUtils.hasText(keyword)) {
            query.and(w -> w.like("title", keyword).or().like("content", keyword));
        }

        // 随机排序 (适合广场瞎逛)
        query.last("ORDER BY RAND()");

        IPage<ForumPost> result = page(page, query);
        handlePostResult(result.getRecords(), token);
        return result;
    }

    // 7. 我的发布
    @Override
    public IPage<ForumPost> getMyPostList(String token, Page<ForumPost> page, Integer status) {
        String username = JwtUtil.getUsername(token);
        User user = userMapper.selectOne(new QueryWrapper<User>().eq("username", username));

        QueryWrapper<ForumPost> query = new QueryWrapper<>();
        query.eq("publisher_id", user.getId());

        if (status != null) {
            // 指定状态 -> 按该状态时间倒序
            query.eq("status", status);
            query.orderByDesc(getPostTimeColumn(status));
        } else {
            // 查全部 -> 自定义顺序：0 -> 1 -> -1 -> -2
            // 并且按各自的时间倒序
            String sql = "ORDER BY FIELD(status, 0, 1, -1, -2), " +
                    "CASE status " +
                    "WHEN 0 THEN create_time " +
                    "WHEN 1 THEN audit_time " +
                    "WHEN -1 THEN audit_time " +
                    "WHEN -2 THEN remove_time " +
                    "ELSE create_time END DESC";
            query.last(sql);
        }

        IPage<ForumPost> result = page(page, query);
        handlePostResult(result.getRecords(), token);
        return result;
    }

    // 8. 他人主页
    @Override
    public IPage<ForumPost> getUserPostList(String token, Page<ForumPost> page, Long targetUserId) {
        QueryWrapper<ForumPost> query = new QueryWrapper<>();
        query.eq("publisher_id", targetUserId);

        // 只能看已发布的
        query.eq("status", 1);
        query.orderByDesc("audit_time");

        IPage<ForumPost> result = page(page, query);
        handlePostResult(result.getRecords(), token);
        return result;
    }

    // 9. 管理员列表
    @Override
    public IPage<ForumPost> getAdminPostList(String token, Page<ForumPost> page, Integer status, Long userId) {
        if (!"admin".equals(JwtUtil.getUserType(token))) throw new RuntimeException("无权操作");

        QueryWrapper<ForumPost> query = new QueryWrapper<>();

        if (status != null) query.eq("status", status);
        if (userId != null) query.eq("publisher_id", userId);

        // 排序逻辑优化
        if (status != null) {
            // 指定状态 -> 按对应时间倒序
            // 特例：如果是待审核(0)，按发布时间正序(先来先审)
            if (status == 0) {
                query.orderByAsc("create_time");
            } else {
                query.orderByDesc(getPostTimeColumn(status));
            }
        } else {
            // 查全部 -> 统一按 create_time 倒序
            query.orderByDesc("create_time");
        }

        IPage<ForumPost> result = page(page, query);
        handlePostResult(result.getRecords(), token);
        return result;
    }

    // [修改] 收藏帖子
    @Override
    @Transactional
    public void collectPost(String token, Long postId) {
        String username = JwtUtil.getUsername(token);
        User user = userMapper.selectOne(new QueryWrapper<User>().eq("username", username));

        ForumPost post = getById(postId);
        if (post == null) throw new RuntimeException("帖子不存在");

        // 1. 禁止收藏自己的帖子
        if (post.getPublisherId().equals(user.getId())) {
            throw new RuntimeException("不能收藏自己的帖子");
        }

        // 2. 查重
        QueryWrapper<ForumCollection> query = new QueryWrapper<>();
        query.eq("user_id", user.getId());
        query.eq("post_id", postId);
        if (collectionMapper.selectCount(query) > 0) {
            throw new RuntimeException("已收藏过");
        }

        // 3. 插入记录
        ForumCollection fc = new ForumCollection();
        fc.setUserId(user.getId());
        fc.setPostId(postId);
        fc.setCreateTime(LocalDateTime.now());
        collectionMapper.insert(fc);

        // 4. [并发安全] 更新计数 +1
        update(new LambdaUpdateWrapper<ForumPost>()
                .eq(ForumPost::getId, postId)
                .setSql("collect_count = collect_count + 1"));
    }

    // [修改] 取消收藏
    @Override
    @Transactional
    public void uncollectPost(String token, Long postId) {
        String username = JwtUtil.getUsername(token);
        User user = userMapper.selectOne(new QueryWrapper<User>().eq("username", username));

        // 1. 删除记录
        QueryWrapper<ForumCollection> query = new QueryWrapper<>();
        query.eq("user_id", user.getId());
        query.eq("post_id", postId);
        int rows = collectionMapper.delete(query);

        // 2. [并发安全] 更新计数 -1
        if (rows > 0) {
            update(new LambdaUpdateWrapper<ForumPost>()
                    .eq(ForumPost::getId, postId)
                    .gt(ForumPost::getCollectCount, 0) // 防止减成负数
                    .setSql("collect_count = collect_count - 1"));
        }
    }

    // [新增] 我的收藏列表
    @Override
    public IPage<ForumPost> getMyCollectedList(String token, Page<ForumPost> page) {
        String username = JwtUtil.getUsername(token);
        User user = userMapper.selectOne(new QueryWrapper<User>().eq("username", username));

        // 1. 查收藏表
        QueryWrapper<ForumCollection> cQuery = new QueryWrapper<>();
        cQuery.eq("user_id", user.getId());
        cQuery.orderByDesc("create_time");
        List<ForumCollection> list = collectionMapper.selectList(cQuery);

        if (list.isEmpty()) return new Page<>();

        List<Long> postIds = list.stream().map(ForumCollection::getPostId).collect(Collectors.toList());

        // 2. 查帖子详情
        QueryWrapper<ForumPost> query = new QueryWrapper<>();
        query.in("id", postIds);
        // 只展示未下架的? 或者全展示? 既然是收藏夹，通常不管状态，或者标灰显示已失效
        // 这里为了简单，不做状态过滤

        IPage<ForumPost> result = page(page, query);
        handlePostResult(result.getRecords(), token);

        // 强制设为已收藏
        for (ForumPost p : result.getRecords()) {
            p.setIsCollected(true);
        }

        return result;
    }

    // [新增] 点赞
    @Override
    @Transactional
    public void likePost(String token, Long postId) {
        String username = JwtUtil.getUsername(token);
        User user = userMapper.selectOne(new QueryWrapper<User>().eq("username", username));

        ForumPost post = getById(postId);
        if (post == null) throw new RuntimeException("帖子不存在");

        // 1. 禁止点赞自己的帖子
        if (post.getPublisherId().equals(user.getId())) {
            throw new RuntimeException("不能点赞自己的帖子");
        }

        // 2. 查重
        QueryWrapper<ForumLike> query = new QueryWrapper<>();
        query.eq("user_id", user.getId());
        query.eq("post_id", postId);
        if (likeMapper.selectCount(query) > 0) {
            throw new RuntimeException("已点赞过");
        }

        // 3. 插入记录
        ForumLike like = new ForumLike();
        like.setUserId(user.getId());
        like.setPostId(postId);
        like.setCreateTime(LocalDateTime.now());
        likeMapper.insert(like);

        // 4. [并发安全] 更新计数 +1
        update(new LambdaUpdateWrapper<ForumPost>()
                .eq(ForumPost::getId, postId)
                .setSql("like_count = like_count + 1"));
    }

    // [新增] 取消点赞
    @Override
    @Transactional
    public void unlikePost(String token, Long postId) {
        String username = JwtUtil.getUsername(token);
        User user = userMapper.selectOne(new QueryWrapper<User>().eq("username", username));

        // 1. 删除记录
        QueryWrapper<ForumLike> query = new QueryWrapper<>();
        query.eq("user_id", user.getId());
        query.eq("post_id", postId);
        int rows = likeMapper.delete(query);

        // 2. [并发安全] 更新计数 -1
        if (rows > 0) {
            update(new LambdaUpdateWrapper<ForumPost>()
                    .eq(ForumPost::getId, postId)
                    .gt(ForumPost::getLikeCount, 0) // 防止减成负数
                    .setSql("like_count = like_count - 1"));
        }
    }

    // [新增] 发布评论
    @Override
    @Transactional
    public ForumComment createComment(String token, ForumComment comment) {
        String username = JwtUtil.getUsername(token);
        User user = userMapper.selectOne(new QueryWrapper<User>().eq("username", username));
        if (user == null) throw new RuntimeException("用户不存在");

        ForumPost post = getById(comment.getPostId());
        if (post == null) throw new RuntimeException("帖子不存在");

        // 只有已发布的帖子才能评论
        if (post.getStatus() != 1) {
            throw new RuntimeException("该帖子暂不支持评论");
        }

        // 1. 保存评论
        comment.setUserId(user.getId());
        comment.setCreateTime(LocalDateTime.now());
        // content 前端已传
        commentMapper.insert(comment);

        // 2. [并发安全] 更新帖子评论数 +1
        update(new LambdaUpdateWrapper<ForumPost>()
                .eq(ForumPost::getId, comment.getPostId())
                .setSql("comment_count = comment_count + 1"));

        // 3. [新增] 填充并返回完整评论对象 (给前端展示用)
        // 填充发评人信息
        comment.setUserNickname(user.getNickname());
        comment.setUserAvatar(user.getAvatar());

        // 填充 isMe (肯定是自己发的)
        comment.setIsMe(true);

        // 填充 isOwner (是不是楼主发的)
        if (post.getPublisherId().equals(user.getId())) {
            comment.setIsOwner(true);
        } else {
            comment.setIsOwner(false);
        }

        return comment;
    }

    // [新增] 删除评论 (权限控制核心)
    @Override
    @Transactional
    public void deleteComment(String token, Long commentId) {
        String username = JwtUtil.getUsername(token);
        String userType = JwtUtil.getUserType(token); // "user" or "admin"

        ForumComment comment = commentMapper.selectById(commentId);
        if (comment == null) throw new RuntimeException("评论不存在");

        ForumPost post = getById(comment.getPostId());

        // === 权限判定逻辑 ===
        boolean canDelete = false;

        if ("admin".equals(userType)) {
            // 1. 管理员：拥有最高权限，谁的都能删
            canDelete = true;
        } else {
            // 2. 普通用户
            User currentUser = userMapper.selectOne(new QueryWrapper<User>().eq("username", username));

            // A. 自己发的评论 -> 能删
            if (comment.getUserId().equals(currentUser.getId())) {
                canDelete = true;
            }
            // B. 我是帖主 -> 能删别人在我帖子下的评论
            else if (post != null && post.getPublisherId().equals(currentUser.getId())) {
                canDelete = true;
            }
        }

        if (!canDelete) {
            throw new RuntimeException("无权删除此评论");
        }

        // 执行删除
        commentMapper.deleteById(commentId);

        // 更新帖子评论数 -1
        update(new LambdaUpdateWrapper<ForumPost>()
                .eq(ForumPost::getId, comment.getPostId())
                .gt(ForumPost::getCommentCount, 0) // 防止减成负数
                .setSql("comment_count = comment_count - 1"));
    }

    // [新增] 获取评论列表 (分页 + 填充信息)
    @Override
    public IPage<ForumComment> getCommentList(String token, Page<ForumComment> page, Long postId) {
        // 1. 查询评论
        QueryWrapper<ForumComment> query = new QueryWrapper<>();
        query.eq("post_id", postId);
        query.orderByDesc("create_time"); // 按时间倒序
        IPage<ForumComment> result = commentMapper.selectPage(page, query);

        // 2. 获取当前查看者信息 (用于判断 isMe)
        User viewer = null;
        if (StringUtils.hasText(token) && "user".equals(JwtUtil.getUserType(token))) {
            String username = JwtUtil.getUsername(token);
            viewer = userMapper.selectOne(new QueryWrapper<User>().eq("username", username));
        }

        // 3. 获取帖主ID (用于判断 isOwner)
        ForumPost post = getById(postId);
        Long ownerId = (post != null) ? post.getPublisherId() : null;

        // 4. 填充信息
        for (ForumComment c : result.getRecords()) {
            // A. 填充评论人信息
            User u = userMapper.selectById(c.getUserId());
            if (u != null) {
                c.setUserNickname(u.getNickname());
                c.setUserAvatar(u.getAvatar());
            }

            // B. 填充 isMe (是否是我发的)
            if (viewer != null) {
                c.setIsMe(viewer.getId().equals(c.getUserId()));
            } else {
                c.setIsMe(false);
            }

            // C. 填充 isOwner (是否是帖主发的)
            if (ownerId != null) {
                c.setIsOwner(ownerId.equals(c.getUserId()));
            } else {
                c.setIsOwner(false);
            }
        }

        return result;
    }

    @Override
    public IPage<ForumComment> getAdminCommentList(String token, Page<ForumComment> page, Long postId) {
        // 1. 鉴权
        if (!"admin".equals(JwtUtil.getUserType(token))) {
            throw new RuntimeException("无权操作");
        }

        // 2. 查询评论
        QueryWrapper<ForumComment> query = new QueryWrapper<>();
        query.eq("post_id", postId);
        query.orderByDesc("create_time"); // 按时间倒序

        IPage<ForumComment> result = commentMapper.selectPage(page, query);

        // 获取帖主ID (用于判断 isOwner)
        ForumPost post = getById(postId);
        Long ownerId = (post != null) ? post.getPublisherId() : null;

        // 3. 填充发评人信息 (仅昵称头像)
        for (ForumComment c : result.getRecords()) {
            User u = userMapper.selectById(c.getUserId());
            if (u != null) {
                c.setUserNickname(u.getNickname());
                c.setUserAvatar(u.getAvatar());
            }

            // 填充 isOwner (是否是帖主发的)
            if (ownerId != null) {
                c.setIsOwner(ownerId.equals(c.getUserId()));
            } else {
                c.setIsOwner(null);
            }
            // 管理员不需要 isMe 标记，保持 null 即可
        }

        return result;
    }

    // [修改] 统一处理方法：脱敏与状态填充
    private void handlePostResult(List<ForumPost> list, String viewerToken) {
        if (list == null || list.isEmpty()) return;

        User viewer = null;
        boolean isUser = true; // 标记是否为普通用户

        // 1. 解析查看者身份
        if (StringUtils.hasText(viewerToken)) {
            String type = JwtUtil.getUserType(viewerToken);
            String username = JwtUtil.getUsername(viewerToken);

            if ("user".equals(type)) {
                isUser = true;
                viewer = userMapper.selectOne(new QueryWrapper<User>().eq("username", username));
            }
        }

        for (ForumPost post : list) {
            // ... (原有的 publisher 填充逻辑保持不变) ...
            if (post.getPublisherId() != null) {
                User p = userMapper.selectById(post.getPublisherId());
                if (p != null) {
                    post.setPublisherNickname(p.getNickname());
                    post.setPublisherAvatar(p.getAvatar());
                }
            }

            // ... (原有的 auditorId 脱敏逻辑保持不变，管理员可见，普通用户null) ...
            if (isUser) { // 普通用户要把审核员ID抹掉
                post.setAuditorId(null);
            }

            // === 核心修改：收藏与点赞状态 ===

            // 默认全为 false
            post.setIsCollected(false);
            post.setIsLiked(false);

            // 只有 [普通用户] 且 [看别人的帖子] 时，才去修改状态
            if (isUser && viewer != null && !post.getPublisherId().equals(viewer.getId())) {

                // 查收藏
                QueryWrapper<ForumCollection> qCollect = new QueryWrapper<>();
                qCollect.eq("user_id", viewer.getId());
                qCollect.eq("post_id", post.getId());
                post.setIsCollected(collectionMapper.selectCount(qCollect) > 0);

                // 查点赞
                QueryWrapper<ForumLike> qLike = new QueryWrapper<>();
                qLike.eq("user_id", viewer.getId());
                qLike.eq("post_id", post.getId());
                post.setIsLiked(likeMapper.selectCount(qLike) > 0);
            }
        }
    }

    // [辅助方法] 获取帖子状态对应的时间字段
    private String getPostTimeColumn(Integer status) {
        if (status == null) return "create_time";
        switch (status) {
            case 0:
                return "create_time";
            case 1:
                return "audit_time";  // 已发布看审核通过时间
            case -1:
                return "audit_time"; // 拒绝看审核时间
            case -2:
                return "remove_time"; // 下架看下架时间
            default:
                return "create_time";
        }
    }
}