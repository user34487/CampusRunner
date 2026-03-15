package com.example.campus.common.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;

import java.util.Date;

public class JwtUtil {

    // 密钥
    private static final String SECRET_KEY = "This_Is_My_Project_Campus_Runner";
    // 过期时间：7天
    private static final long EXPIRE_TIME = 7 * 24 * 60 * 60 * 1000;

    /**
     * 生成 Token
     *
     * @param username 用户名
     * @param userType 身份类型："student" 或 "admin"
     */
    public static String createToken(Long userId, String username, String userType) {
        return Jwts.builder()
                .setSubject(username)        // 存用户名
                .claim("id", userId)     // <--- 新增：存入 ID
                .claim("type", userType)     // 存身份类型
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + EXPIRE_TIME))
                .signWith(SignatureAlgorithm.HS256, SECRET_KEY)
                .compact();
    }

    // [新增] 解析 Token 获取 userId (Long)
    public static Long getUserId(String token) {
        try {
            // Integer 转 Long (JWT 默认存的是 Integer)
            return Long.valueOf(getTokenBody(token).get("id").toString());
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 解析 Token 获取用户名
     */
    public static String getUsername(String token) {
        try {
            return getTokenBody(token).getSubject();
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 解析 Token 获取身份类型
     *
     * @return "student" 或 "admin"
     */
    public static String getUserType(String token) {
        try {
            return (String) getTokenBody(token).get("type");
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 校验 Token 是否有效
     */
    public static boolean checkToken(String token) {
        return getUsername(token) != null;
    }

    private static Claims getTokenBody(String token) {
        return Jwts.parser()
                .setSigningKey(SECRET_KEY)
                .parseClaimsJws(token)
                .getBody();
    }
}