package com.unicom.video_server.utils;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class PhoneNumberValidator {
    private static final String PHONE_REGEX = "^1[3-9]\\d{9}$";
    private static final Pattern PATTERN = Pattern.compile(PHONE_REGEX);

    /**
     * 校验手机号列表，返回合法的手机号
     * @param userNames 输入的用户名字符串列表（需为手机号格式）
     * @return 合法的手机号列表
     */
    public static List<String> validateAndFilterPhoneNumbers(List<String> userNames) {
        if (userNames == null || userNames.isEmpty()) {
            return new ArrayList<>(); // 空列表直接返回
        }

        List<String> validPhones = new ArrayList<>();
        for (String userName : userNames) {
            // 去除前后空格（处理可能的输入空格）
            String trimmedPhone = userName.trim();

            // 校验格式
            if (isValidPhoneNumber(trimmedPhone)) {
                validPhones.add(trimmedPhone); // 合法手机号加入结果列表
            }
            // 不合法的自动过滤，可根据需要记录日志
        }

        return validPhones;
    }

    /**
     * 单个手机号格式校验
     */
    private static boolean isValidPhoneNumber(String phone) {
        return PATTERN.matcher(phone).matches();
    }
}
