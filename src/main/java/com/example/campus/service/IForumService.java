package com.example.campus.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.example.campus.entity.ForumComment;
import com.example.campus.entity.ForumPost;

public interface IForumService extends IService<ForumPost> {

    // 1. [用户] 发布帖子
    void createPost(String token, ForumPost post);

    // 2. [管理员] 审核帖子
    void auditPost(String token, Long postId, boolean pass);

    // 3. [管理员] 强制下架
    void forceDeletePost(String token, Long postId);

    // 4. [用户] 删除自己的帖子
    void deleteMyPost(String token, Long postId);

    // 5. [公共] 获取帖子详情 (浏览量+1)
    ForumPost getPostDetail(String token, Long postId);

    // 6. [公共] 首页广场列表 (随机推荐 + 分页)
    IPage<ForumPost> getSquareList(String token, Page<ForumPost> page, String keyword);

    // 7. [用户] 我的发布列表
    IPage<ForumPost> getMyPostList(String token, Page<ForumPost> page, Integer status);

    // 8. [用户] 他人主页帖子列表
    IPage<ForumPost> getUserPostList(String token, Page<ForumPost> page, Long targetUserId);

    // 9. [管理员] 帖子管理列表
    IPage<ForumPost> getAdminPostList(String token, Page<ForumPost> page, Integer status, Long userId);

    // 10.收藏帖子
    void collectPost(String token, Long postId);

    // 11.取消收藏
    void uncollectPost(String token, Long postId);

    // 12.我的收藏
    IPage<ForumPost> getMyCollectedList(String token, Page<ForumPost> page);

    // 13.点赞帖子
    void likePost(String token, Long postId);

    // 14.取消点赞
    void unlikePost(String token, Long postId);

    // 15.发布评论，返回新评论对象
    ForumComment createComment(String token, ForumComment comment);

    // 16.删除评论
    void deleteComment(String token, Long commentId);

    // 17.评论列表
    IPage<ForumComment> getCommentList(String token, Page<ForumComment> page, Long postId);

    // 18.管理员获取评论列表 (无视删除权限，单纯查看)
    IPage<ForumComment> getAdminCommentList(String token, Page<ForumComment> page, Long postId);
}