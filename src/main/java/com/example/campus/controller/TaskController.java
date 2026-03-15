package com.example.campus.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.campus.common.Result;
import com.example.campus.entity.TaskOrder;
import com.example.campus.service.ITaskService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/task")
public class TaskController {

    @Autowired
    private ITaskService taskService;

    // 1. 发布求助帖
    @PostMapping("/create")
    public Result<?> create(
            @RequestHeader("token") String token,
            @RequestBody TaskOrder task) {
        try {
            taskService.createTask(token, task);
            return Result.success("发布成功，请等待审核");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // 2. 抢单
    @PostMapping("/grab/{id}")
    public Result<?> grab(
            @RequestHeader("token") String token,
            @PathVariable Long id) {
        try {
            taskService.grabTask(token, id);
            return Result.success("接单成功！请尽快联系发布者");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // 3. 提交完成 (接单人)
    @PostMapping("/complete/{id}")
    public Result<?> complete(
            @RequestHeader("token") String token,
            @PathVariable Long id) {
        try {
            taskService.completeTask(token, id);
            return Result.success("已提交，等待发布者确认");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // 4. 确认收货 (发布者)
    @PostMapping("/confirm/{id}")
    public Result<?> confirm(
            @RequestHeader("token") String token,
            @PathVariable Long id) {
        try {
            taskService.confirmTask(token, id);
            return Result.success("订单已完成");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // 5. 取消订单
    @PostMapping("/cancel/{id}")
    public Result<?> cancel(
            @RequestHeader("token") String token,
            @PathVariable Long id) {
        try {
            taskService.cancelTask(token, id);
            return Result.success("订单已取消");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // [新] 首页大厅 (搜索 + 分页)
    @GetMapping("/home")
    public Result<IPage<TaskOrder>> getHome(
            @RequestHeader("token") String token,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String keyword) {
        try {
            Page<TaskOrder> page = new Page<>(pageNum, pageSize);
            return Result.success(taskService.getHomePageList(token, page, keyword));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // [新] 我的发布
    @GetMapping("/my/published")
    public Result<IPage<TaskOrder>> getMyPublished(
            @RequestHeader("token") String token,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) Integer status) {
        try {
            Page<TaskOrder> page = new Page<>(pageNum, pageSize);
            return Result.success(taskService.getMyPublishedList(token, page, status));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // [新] 我的接单
    @GetMapping("/my/grabbed")
    public Result<IPage<TaskOrder>> getMyGrabbed(
            @RequestHeader("token") String token,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) Integer status) {
        try {
            Page<TaskOrder> page = new Page<>(pageNum, pageSize);
            return Result.success(taskService.getMyGrabbedList(token, page, status));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // [新] 他人主页 (看别人的帖子)
    @GetMapping("/user/{targetUserId}")
    public Result<IPage<TaskOrder>> getUserProfile(
            @RequestHeader("token") String token,
            @PathVariable Long targetUserId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        try {
            Page<TaskOrder> page = new Page<>(pageNum, pageSize);
            return Result.success(taskService.getUserProfileList(token, page, targetUserId));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }

    }

    // 通过 id 查订单
    @GetMapping("/{id}")
    public Result<TaskOrder> getTaskDetail(
            @RequestHeader("token") String token,
            @PathVariable Long id) {
        try {
            TaskOrder result = taskService.getTaskDetail(token, id);
            return Result.success(result);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // [新增] 收藏
    @PostMapping("/collect/{id}")
    public Result<?> collect(@RequestHeader("token") String token, @PathVariable Long id) {
        try {
            taskService.collectTask(token, id);
            return Result.success("收藏成功");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // [新增] 取消收藏
    @PostMapping("/uncollect/{id}")
    public Result<?> uncollect(@RequestHeader("token") String token, @PathVariable Long id) {
        try {
            taskService.uncollectTask(token, id);
            return Result.success("取消收藏成功");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // [新增] 我的收藏列表
    @GetMapping("/my/collected")
    public Result<IPage<TaskOrder>> getCollected(
            @RequestHeader("token") String token,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {

        Page<TaskOrder> page = new Page<>(pageNum, pageSize);
        return Result.success(taskService.getMyCollectedList(token, page));
    }

    // [新增] 他人主页 - 接单记录
    // GET /task/user/grabbed/{targetUserId}
    @GetMapping("/user/grabbed/{targetUserId}")
    public Result<IPage<TaskOrder>> getUserGrabbedProfile(
            @RequestHeader("token") String token,
            @PathVariable Long targetUserId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {

        Page<TaskOrder> page = new Page<>(pageNum, pageSize);
        return Result.success(taskService.getUserGrabbedProfileList(token, page, targetUserId));
    }
}