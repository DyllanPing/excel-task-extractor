package com.unicom.video_server.utils;

import java.security.SecureRandom;

public class UniquePasswordGenerator {

    public static String generateUniquePassword() {
        String charPool = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789!@#$%&*";
        SecureRandom random = new SecureRandom();
        
        // 将字符池转换为数组以便洗牌
        char[] chars = charPool.toCharArray();
        
        // Fisher-Yates 洗牌算法
        for (int i = chars.length - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            // 交换 chars[i] 和 chars[j]
            char temp = chars[i];
            chars[i] = chars[j];
            chars[j] = temp;
        }
        
        // 取打乱后的数组前8位组成密码
        return new String(chars, 0, 8);
    }
}