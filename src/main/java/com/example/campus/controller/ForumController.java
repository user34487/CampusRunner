package com.example.campus.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.campus.common.Result;
import com.example.campus.entity.ForumComment;
import com.example.campus.entity.ForumPost;
import com.example.campus.service.IForumService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/forum")
public class ForumController {

    @Autowired
    private IForumService forumService;

    // 1. 发布帖子
    @PostMapping("/create")
    public Result<?> create(@RequestHeader("token") String token, @RequestBody ForumPost post) {
        try {
            forumService.createPost(token, post);
            return Result.success("发布成功，等待审核");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // 2. 广场列表
    @GetMapping("/square")
    public Result<IPage<ForumPost>> getSquare(
            @RequestHeader("token") String token,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String keyword) {
        Page<ForumPost> page = new Page<>(pageNum, pageSize);
        return Result.success(forumService.getSquareList(token, page, keyword));
    }

    // 3. 帖子详情 (浏览量+1)
    @GetMapping("/{id}")
    public Result<ForumPost> getDetail(@RequestHeader("token") String token, @PathVariable Long id) {
        try {
            return Result.success(forumService.getPostDetail(token, id));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // 4. 我的发布
    @GetMapping("/my/published")
    public Result<IPage<ForumPost>> getMyList(
            @RequestHeader("token") String token,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) Integer status) {
        Page<ForumPost> page = new Page<>(pageNum, pageSize);
        return Result.success(forumService.getMyPostList(token, page, status));
    }

    // 5. 他人主页列表
    @GetMapping("/user/{userId}")
    public Result<IPage<ForumPost>> getUserList(
            @RequestHeader("token") String token,
            @PathVariable Long userId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        Page<ForumPost> page = new Page<>(pageNum, pageSize);
        return Result.success(forumService.getUserPostList(token, page, userId));
    }

    // 6. 删除自己的帖子
    @DeleteMapping("/delete/{id}")
    public Result<?> deleteMy(@RequestHeader("token") String token, @PathVariable Long id) {
        try {
            forumService.deleteMyPost(token, id);
            return Result.success("删除成功");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // [新增] 收藏
    @PostMapping("/collect/{id}")
    public Result<?> collect(@RequestHeader("token") String token, @PathVariable Long id) {
        forumService.collectPost(token, id);
        return Result.success("收藏成功");
    }

    // [新增] 取消收藏
    @PostMapping("/uncollect/{id}")
    public Result<?> uncollect(@RequestHeader("token") String token, @PathVariable Long id) {
        forumService.uncollectPost(token, id);
        return Result.success("取消收藏成功");
    }

    // [新增] 我的收藏列表
    @GetMapping("/my/collected")
    public Result<IPage<ForumPost>> getCollected(
            @RequestHeader("token") String token,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        Page<ForumPost> page = new Page<>(pageNum, pageSize);
        return Result.success(forumService.getMyCollectedList(token, page));
    }

    // [新增] 点赞
    @PostMapping("/like/{id}")
    public Result<?> like(@RequestHeader("token") String token, @PathVariable Long id) {
        try {
            forumService.likePost(token, id);
            return Result.success("点赞成功");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // [新增] 取消点赞
    @PostMapping("/unlike/{id}")
    public Result<?> unlike(@RequestHeader("token") String token, @PathVariable Long id) {
        try {
            forumService.unlikePost(token, id);
            return Result.success("取消点赞成功");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // [修改] 发布评论
    @PostMapping("/comment/create")
    public Result<ForumComment> createComment(@RequestHeader("token") String token, @RequestBody ForumComment comment) {
        try {
            // 返回完整的评论对象
            ForumComment newComment = forumService.createComment(token, comment);
            return Result.success(newComment);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // [新增] 删除评论
    @DeleteMapping("/comment/delete/{id}")
    public Result<?> deleteComment(@RequestHeader("token") String token, @PathVariable Long id) {
        try {
            forumService.deleteComment(token, id);
            return Result.success("删除成功");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // [新增] 获取某帖子的评论列表
    @GetMapping("/comment/list/{postId}")
    public Result<IPage<ForumComment>> getComments(
            @RequestHeader("token") String token,
            @PathVariable Long postId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {

        Page<ForumComment> page = new Page<>(pageNum, pageSize);
        return Result.success(forumService.getCommentList(token, page, postId));
    }
}