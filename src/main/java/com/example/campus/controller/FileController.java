package com.example.campus.controller;

import com.example.campus.common.Result;
import com.example.campus.service.IFileService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/file")
public class FileController {

    @Autowired
    private IFileService fileService;

    /**
     * 文件上传接口
     */
    @PostMapping("/upload")
    public Result<String> upload(
            @RequestHeader("token") String token,
            @RequestParam("file") MultipartFile file,
            @RequestParam("module") String module) {
        try {
            String fileUrl = fileService.upload(file, module, token);
            return Result.success(fileUrl);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
}