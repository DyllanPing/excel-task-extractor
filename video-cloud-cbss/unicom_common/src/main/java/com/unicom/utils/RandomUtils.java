/**
 * fileName: RandomUtils.java
 * author: YJ
 * date: 2021年8月5日
 * description: 随机数工具
 */
package com.unicom.utils;

import java.security.SecureRandom;
import java.text.SimpleDateFormat;
import java.util.Date;

public class RandomUtils {

    private RandomUtils(){

    }

    /**
     *
     */
    private static final String BASE_VERIFY = "ABCDEFGHJKLMNPQRSTUVWXYZ0123456789";
    /**
     * 毫秒字符串
     */
    private static final String MILL_SECOND_STR = "yyyyMMddHHmmssSSS";

    private static final String NUMBER="0123456789";

    private static final SecureRandom r = new SecureRandom();

    /**
     * 请求流水，要求唯一，建议格式：YYYYMMDDHHMMSS+毫秒(3) +6位随机数
     * @return
     */
    public static String getTransId() {
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat(MILL_SECOND_STR);
        return simpleDateFormat.format(new Date()) + String.format("%06d", (r.nextInt(999999)));
    }

    /**
     * 随机生成字符
     * @param length 需要生成随机字符串的长度
     * @return String
     */
    public static String generateString(int length) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < length; i++) {
            int index = r.nextInt(BASE_VERIFY.length());
            builder.append(BASE_VERIFY.charAt(index));
        }
        return builder.toString();
    }

    /**
     * 随机生成数字
     * @param length 需要生成随机数字的长度
     * @return String
     */
    public static String generateNum(int length){
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < length; i++) {
            int index = r.nextInt(NUMBER.length());
            builder.append(NUMBER.charAt(index));
        }
        return builder.toString();
    }
}
