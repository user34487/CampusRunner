package com.example.campus.config;

import com.example.campus.common.util.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class TokenInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // OPTIONS请求，通过
        if("OPTIONS".equals(request.getMethod())) {
            return true;
        }

        // 从Header中获取token
        String token = request.getHeader("token");

        // 验证请求
        if (token != null && JwtUtil.checkToken(token)) {
            return true;
        }

        // 验证失败
        response.setStatus(401);
        response.setContentType("application/json;charset=utf-8");
        response.getWriter().write("{\"code\":401, \"msg\":\"登录状态失效，请重新登录\"}");
        return false;
    }
}