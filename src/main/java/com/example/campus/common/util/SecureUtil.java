package com.example.campus.common.util;

import org.springframework.util.DigestUtils;
import java.nio.charset.StandardCharsets;

public class SecureUtil {
    /**
     * 将字符串进行 MD5 加密
     */
    public static String md5(String text) {
        if (text == null){
            return null;
        }
        return DigestUtils.md5DigestAsHex(text.getBytes(StandardCharsets.UTF_8));
    }
}
