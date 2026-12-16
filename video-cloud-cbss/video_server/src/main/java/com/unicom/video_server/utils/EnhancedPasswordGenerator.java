package com.unicom.video_server.utils;

import java.security.SecureRandom;

public class EnhancedPasswordGenerator {
    
    private static final String UPPER_CASE = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final String LOWER_CASE = "abcdefghijklmnopqrstuvwxyz";
    private static final String DIGITS = "0123456789";
    private static final String SPECIALS = "!@#$%^&*()_+-=[]{}|;:',.<>?/";
    private static final String ALL_CHARS = UPPER_CASE + LOWER_CASE + DIGITS + SPECIALS;
    
    private static final SecureRandom RANDOM = new SecureRandom();
    
    public static String generatePassword(int length) {
        if (length < 8) {
            throw new IllegalArgumentException("密码长度必须至少为8位");
        }

        String password;
        do {
            password = generateCandidatePassword(length);
        } while (!meetsRequirements(password)); // 检查密码是否符合要求

        return password;
    }

    /**
     * 生成强密码：必须同时包含大写字母、小写字母、数字和特殊字符。
     * @param length 密码长度，有效范围 8-20
     */
    public static String generateStrongPassword(int length) {
        if (length < 8 || length > 20) {
            throw new IllegalArgumentException("密码长度必须为8-20位");
        }

        StringBuilder sb = new StringBuilder(length);
        // 每类至少一个
        sb.append(UPPER_CASE.charAt(RANDOM.nextInt(UPPER_CASE.length())));
        sb.append(LOWER_CASE.charAt(RANDOM.nextInt(LOWER_CASE.length())));
        sb.append(DIGITS.charAt(RANDOM.nextInt(DIGITS.length())));
        sb.append(SPECIALS.charAt(RANDOM.nextInt(SPECIALS.length())));

        // 剩余位置从全部字符集中随机选取（允许重复）
        for (int i = sb.length(); i < length; i++) {
            sb.append(ALL_CHARS.charAt(RANDOM.nextInt(ALL_CHARS.length())));
        }

        // 打乱顺序，避免前四位固定为四类字符
        char[] chars = sb.toString().toCharArray();
        for (int i = chars.length - 1; i > 0; i--) {
            int j = RANDOM.nextInt(i + 1);
            char tmp = chars[i];
            chars[i] = chars[j];
            chars[j] = tmp;
        }
        return new String(chars);
    }
    
    private static String generateCandidatePassword(int length) {
        StringBuilder sb = new StringBuilder(length);
        java.util.Set<Character> usedChars = new java.util.HashSet<>();
        
        while (sb.length() < length) {
            int index = RANDOM.nextInt(ALL_CHARS.length());
            char randomChar = ALL_CHARS.charAt(index);
            if (usedChars.add(randomChar)) {
                sb.append(randomChar);
            }
        }
        return sb.toString();
    }
    
    // 检查密码是否包含至少两类字符
    private static boolean meetsRequirements(String password) {
        boolean hasUpper = false;
        boolean hasLower = false;
        boolean hasDigit = false;
        boolean hasSpecial = false;
        
        for (char c : password.toCharArray()) {
            if (UPPER_CASE.indexOf(c) != -1) hasUpper = true;
            else if (LOWER_CASE.indexOf(c) != -1) hasLower = true;
            else if (DIGITS.indexOf(c) != -1) hasDigit = true;
            else if (SPECIALS.indexOf(c) != -1) hasSpecial = true;
        }
        
        // 计算字符类型数量
        int typeCount = 0;
        if (hasUpper) typeCount++;
        if (hasLower) typeCount++;
        if (hasDigit) typeCount++;
        if (hasSpecial) typeCount++;
        
        return typeCount >= 2; // 至少包含两类
    }
    
    /**
     * 按固定结构生成密码：大写字母 + 小写字母 + 特殊符号 + 手机号
     * 符合正则 /^(?=.*[A-Z])(?=.*[a-z])(?=.*\d)(?=.*[!@#$%^&*()\-_=+{};:,<.>])[A-Za-z\d!@#$%^&*()\-_=+{};:,<.>]{8,20}$/
     * <p>
     * 示例：A a ! 13800138000 → Aa!13800138000
     *
     * @param phone 用户手机号（11位）
     */
    public static String generatePasswordWithPhone(String phone) {
        if (phone == null || phone.length() != 11) {
            throw new IllegalArgumentException("手机号必须为11位");
        }
        StringBuilder sb = new StringBuilder();
        sb.append(UPPER_CASE.charAt(RANDOM.nextInt(UPPER_CASE.length())));
        sb.append(LOWER_CASE.charAt(RANDOM.nextInt(LOWER_CASE.length())));
        sb.append(SPECIALS.charAt(RANDOM.nextInt(SPECIALS.length())));
        sb.append(phone);
        return sb.toString();
    }

    public static void main(String[] args) {
        String password = generatePassword(10);
        System.out.println("生成的密码: " + password);
    }
}