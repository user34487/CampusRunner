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
@RequestMapping("/admin/forum")
public class AdminForumController {

    @Autowired
    private IForumService forumService;

    // 1. 管理员列表
    @GetMapping("/list")
    public Result<IPage<ForumPost>> getList(
            @RequestHeader("token") String token,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Long userId) {
        Page<ForumPost> page = new Page<>(pageNum, pageSize);
        return Result.success(forumService.getAdminPostList(token, page, status, userId));
    }

    // 2. 审核
    @PostMapping("/audit/{id}")
    public Result<?> audit(
            @RequestHeader("token") String token,
            @PathVariable Long id,
            @RequestParam boolean pass) {
        try {
            forumService.auditPost(token, id, pass);
            return Result.success(pass ? "已通过" : "已拒绝");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // 3. 强制下架
    @PostMapping("/force_delete/{id}")
    public Result<?> forceDelete(@RequestHeader("token") String token, @PathVariable Long id) {
        try {
            forumService.forceDeletePost(token, id);
            return Result.success("已下架");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // 4. 帖子详情
    @GetMapping("/{id}")
    public Result<ForumPost> getDetail(@RequestHeader("token") String token, @PathVariable Long id) {
        try {
            return Result.success(forumService.getPostDetail(token, id));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // [新增] 管理员查看某帖子的评论列表
    @GetMapping("/comment/list/{postId}")
    public Result<IPage<ForumComment>> getComments(
            @RequestHeader("token") String token,
            @PathVariable Long postId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {

        Page<ForumComment> page = new Page<>(pageNum, pageSize);
        return Result.success(forumService.getAdminCommentList(token, page, postId));
    }

    // [新增] 管理员删除评论 (复用 Service 里的 deleteComment 逻辑即可，因为里面已经判断了 admin 权限)
    @DeleteMapping("/comment/delete/{id}")
    public Result<?> deleteComment(@RequestHeader("token") String token, @PathVariable Long id) {
        try {
            forumService.deleteComment(token, id); // 这个方法里有 admin 权限判断，直接用
            return Result.success("删除成功");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
}