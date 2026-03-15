package com.example.campus.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.campus.common.Result;
import com.example.campus.entity.TaskOrder;
import com.example.campus.service.ITaskService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/admin/task")
public class AdminTaskController {

    @Autowired
    private ITaskService taskService;

    // 审核操作
    // pass: true通过, false拒绝
    @PostMapping("/audit/{id}")
    public Result<?> audit(
            @RequestHeader("token") String token,
            @PathVariable Long id,
            @RequestParam boolean pass) {
        try {
            taskService.auditTask(token, id, pass);
            String msg = pass ? "审核通过" : "已拒绝";
            return Result.success(msg);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // 管理员查询列表 (支持查状态、查人)
    @GetMapping("/list")
    public Result<IPage<TaskOrder>> getList(
            @RequestHeader("token") String token,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Long userId,    // 精确搜ID
            @RequestParam(required = false) String roleType)// "publisher"/"executor"
    {
        Page<TaskOrder> page = new Page<>(pageNum, pageSize);
        return Result.success(taskService.getAdminTaskList(token, page, status, userId, roleType));
    }

    // 强制取消
    @PostMapping("/force_cancel/{id}")
    public Result<?> forceCancel(
            @RequestHeader("token") String token,
            @PathVariable Long id) {
        try {
            taskService.adminForceCancel(token, id);
            return Result.success("订单已强制取消并退款");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
}