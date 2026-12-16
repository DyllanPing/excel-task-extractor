package com.unicom.video_server.utils;

import java.util.concurrent.ThreadLocalRandom;

public class RandomPortGenerator {
    public static void main(String[] args) {
        // 生成15000-20000之间的随机端口号（包含两端点）
        int port = generateRandomPort(15000, 20000);
        System.out.println("生成的随机端口号：" + port);
    }

    /**
     * 生成指定范围内的随机端口号
     * @param min 最小端口号（包含）
     * @param max 最大端口号（包含）
     * @return 随机端口号
     */
    public static int generateRandomPort(int min, int max) {
        // 验证范围合法性（端口号有效范围是0-65535）
        if (min < 0 || max > 65535 || min > max) {
            throw new IllegalArgumentException("无效的端口范围");
        }
        // 生成[min, max]之间的随机数：nextInt(max - min + 1)生成0到范围差的随机数，再加min
        return ThreadLocalRandom.current().nextInt(max - min + 1) + min;
    }
}