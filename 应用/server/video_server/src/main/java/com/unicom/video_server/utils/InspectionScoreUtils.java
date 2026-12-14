package com.unicom.video_server.utils;

/** 巡店完整模板均分与单项计分，余数仅归排序末项。 */
public final class InspectionScoreUtils {
    private InspectionScoreUtils() { }

    public static int share(int total, int count, int index) {
        if (count == 0) return 0;
        return index == count - 1 ? total - total / count * (count - 1) : total / count;
    }

    public static int actual(int score, String status) {
        if ("unqualified".equals(status) || "not_applicable".equals(status)) return 0;
        if ("deducted".equals(status)) return score - score / 2;
        if ("qualified".equals(status)) return score;
        throw new com.unicom.handler.ServiceException("未知点检状态");
    }
}
