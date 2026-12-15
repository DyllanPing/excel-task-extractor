package com.unicom.video_server.service;

import com.unicom.video_server.vo.ReportTrafficDailyVO;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * 报表参考值与评分计算（固定规则）。
 *
 * P3 内嵌使用；P4 生成评分日快照时复用同一套计算，避免两处口径漂移。
 * 空值语义：参考值为 0 天样本时返回 null；任一评分依赖为空时返回 null，不得用 0 冒充。
 */
@Component
public class ReportScoreCalculator {

    public static final int REF30_DAYS = 30;
    public static final int HIST_PEAK_DAYS = 90;

    private static final int FLOW_SCORE_MIN = 50;
    private static final int FLOW_SCORE_MAX = 100;
    private static final int ALARM_SCORE_MIN = 40;
    private static final int ALARM_SCORE_MAX = 100;
    private static final double FLOW_WEIGHT = 0.6;
    private static final double ALARM_WEIGHT = 0.4;

    /**
     * 计算指定日期的参考值；窗口不含当日。
     *
     * @param series 已按日期返回的客流序列，需覆盖 [date-90, date-1]
     */
    public Reference reference(List<ReportTrafficDailyVO> series, LocalDate date) {
        Reference reference = new Reference();
        if (series == null || date == null) {
            return reference;
        }
        long inflowSum = 0;
        int sample30 = 0;
        int sample90 = 0;
        Integer histPeak = null;
        for (ReportTrafficDailyVO row : series) {
            if (row == null || row.getStatDate() == null || !Boolean.TRUE.equals(row.getHasData())) {
                continue;
            }
            long daysBefore = ChronoUnit.DAYS.between(row.getStatDate(), date);
            if (daysBefore < 1 || daysBefore > HIST_PEAK_DAYS) {
                continue;
            }
            if (daysBefore <= REF30_DAYS && row.getInflowTotal() != null) {
                inflowSum += row.getInflowTotal();
                sample30++;
            }
            if (row.getPeakVal() != null) {
                sample90++;
                if (histPeak == null || row.getPeakVal() > histPeak) {
                    histPeak = row.getPeakVal();
                }
            }
        }
        reference.setSampleDays30(sample30);
        reference.setRef30(sample30 == 0 ? null : (int) Math.round((double) inflowSum / sample30));
        reference.setSampleDays90(sample90);
        reference.setHistPeak(histPeak);
        return reference;
    }

    public Integer flowScore(Integer inflow, Integer ref30) {
        if (inflow == null || ref30 == null || ref30 <= 0) {
            return null;
        }
        long score = Math.round(75 + ((double) inflow / ref30 - 1) * 30);
        return (int) clamp(score, FLOW_SCORE_MIN, FLOW_SCORE_MAX);
    }

    public Integer alarmHealthScore(Integer alarmTotal) {
        if (alarmTotal == null) {
            return null;
        }
        long score = Math.round(100 - ((double) alarmTotal / 10) * 50);
        return (int) clamp(score, ALARM_SCORE_MIN, ALARM_SCORE_MAX);
    }

    public Integer totalScore(Integer flowScore, Integer alarmHealthScore) {
        if (flowScore == null || alarmHealthScore == null) {
            return null;
        }
        return (int) Math.round(flowScore * FLOW_WEIGHT + alarmHealthScore * ALARM_WEIGHT);
    }

    /**
     * 评分分级：≥85 良好；75–84 达标；65–74 偏低；&lt;65 偏弱（D-06）。
     */
    public Grade scoreGrade(Integer score) {
        if (score == null) {
            return null;
        }
        if (score >= 85) {
            return new Grade("good", "良好");
        }
        if (score >= 75) {
            return new Grade("ok", "达标");
        }
        if (score >= 65) {
            return new Grade("warn", "偏低");
        }
        return new Grade("bad", "偏弱");
    }

    /**
     * 告警分级：0 良好；1–3 达标；4–6 偏多；&gt;6 偏多需关注。
     */
    public Grade alarmGrade(Integer alarmTotal) {
        if (alarmTotal == null) {
            return null;
        }
        if (alarmTotal <= 0) {
            return new Grade("good", "良好");
        }
        if (alarmTotal <= 3) {
            return new Grade("ok", "达标");
        }
        if (alarmTotal <= 6) {
            return new Grade("warn", "偏多");
        }
        return new Grade("bad", "偏多需关注");
    }

    /**
     * 周期告警分级按日均判定。
     */
    public Grade alarmGradeByAvg(Double alarmDailyAvg) {
        if (alarmDailyAvg == null) {
            return null;
        }
        if (alarmDailyAvg <= 0) {
            return new Grade("good", "良好");
        }
        if (alarmDailyAvg <= 3) {
            return new Grade("ok", "达标");
        }
        if (alarmDailyAvg <= 6) {
            return new Grade("warn", "偏多");
        }
        return new Grade("bad", "偏多需关注");
    }

    /**
     * 月度目标 = 当月 1 日的近 30 天日均 × 当月天数；ref30 为空则目标为空。
     */
    public Integer monthTarget(Integer ref30AtMonthFirst, int daysOfMonth) {
        if (ref30AtMonthFirst == null) {
            return null;
        }
        return ref30AtMonthFirst * daysOfMonth;
    }

    /**
     * 月度达成率（百分数，保留 1 位小数）；目标为空或为 0 时返回 null。
     */
    public Double monthAchieveRate(Integer monthInflow, Integer monthTarget) {
        if (monthInflow == null || monthTarget == null || monthTarget <= 0) {
            return null;
        }
        return round1(monthInflow * 100.0 / monthTarget);
    }

    public double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    /**
     * 参考值计算结果。
     */
    public static class Reference {
        private Integer ref30;
        private int sampleDays30;
        private Integer histPeak;
        private int sampleDays90;

        public Integer getRef30() {
            return ref30;
        }

        public void setRef30(Integer ref30) {
            this.ref30 = ref30;
        }

        public int getSampleDays30() {
            return sampleDays30;
        }

        public void setSampleDays30(int sampleDays30) {
            this.sampleDays30 = sampleDays30;
        }

        public Integer getHistPeak() {
            return histPeak;
        }

        public void setHistPeak(Integer histPeak) {
            this.histPeak = histPeak;
        }

        public int getSampleDays90() {
            return sampleDays90;
        }

        public void setSampleDays90(int sampleDays90) {
            this.sampleDays90 = sampleDays90;
        }
    }

    /**
     * 分级结果。
     */
    public static class Grade {
        private final String level;
        private final String name;

        public Grade(String level, String name) {
            this.level = level;
            this.name = name;
        }

        public String getLevel() {
            return level;
        }

        public String getName() {
            return name;
        }
    }
}
