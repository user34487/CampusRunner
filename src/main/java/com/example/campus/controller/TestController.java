package com.example.campus.controller;

import com.example.campus.entity.User;
import com.example.campus.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class TestController {

    @Autowired
    private UserMapper userMapper;

    @GetMapping("/test-db")
    public List<User> testDb() {
        return userMapper.selectList(null);
    }
}