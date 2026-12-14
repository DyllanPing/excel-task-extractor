package com.unicom.video_server.service;

import com.unicom.video_server.vo.ReportAnalysisVO;
import com.unicom.video_server.vo.ReportDailyPointVO;
import com.unicom.video_server.vo.ReportHolidayFestivalVO;
import com.unicom.video_server.vo.ReportHolidayVO;
import com.unicom.video_server.vo.ReportMonthlyPointVO;
import com.unicom.video_server.vo.ReportOverviewVO;
import com.unicom.video_server.vo.ReportPeriodVO;
import com.unicom.video_server.vo.ReportStoreCompareItemVO;
import com.unicom.video_server.vo.ReportStoreCompareVO;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 经营报表标准分析语句渲染。
 *
 * 口径来源：产品原型 analysis-dict.js（24 个情况编码 + 13 条判定规则）。
 * 后端返回 code + text + basis + level + rule，前端只做展示，不出现“建议…”类文案。
 * 模板中的 <b> 强调标签在接口层移除，避免前端直接渲染 HTML。
 */
@Component
public class ReportAnalysisService {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{(\\w+)}");
    private static final DateTimeFormatter MD = DateTimeFormatter.ofPattern("MM-dd");

    private static final Map<String, String> LEVEL_NAMES = new HashMap<>();
    private static final Map<String, String> RULES = new HashMap<>();
    private static final Map<String, Situation> SITUATIONS = new LinkedHashMap<>();

    static {
        LEVEL_NAMES.put("good", "良好");
        LEVEL_NAMES.put("ok", "达标");
        LEVEL_NAMES.put("warn", "需关注");
        LEVEL_NAMES.put("bad", "偏弱");
        LEVEL_NAMES.put("info", "统计事实");

        RULES.put("SCORE_CALC", "客流规模 60% + 告警健康 40% · 系统固定规则自动统计");
        RULES.put("TRAFFIC_SCORE", "客流规模分按当日进入人次对比近30天日均计算");
        RULES.put("ALARM_SCORE", "告警健康分按当日告警数量计算，告警越少得分越高");
        RULES.put("SCORE_GRADE", "满分 100");
        RULES.put("ALARM_GRADE", "0 条良好 · 3 条以内达标 · 超过 6 条需关注");
        RULES.put("FLOW_FLAP", "每天客流上下浮动 10% 以内都算正常");
        RULES.put("WEEKEND_VS_WORK", "周末日均与工作日日均的差值反映客流结构");
        RULES.put("SEG_FLAP", "旬度日均波动在 ±20% 以内属于平稳");
        RULES.put("PEAK_RATIO", "旺淡季差值主要受节假日分布影响");
        RULES.put("HOLI_VS_WORK", "节假日日均 ÷ 平日日均 − 1（%）；告警同步对比日均口径");
        RULES.put("KPI_GRADE", "优于基准 / 达标 / 接近基准 / 需关注");
        RULES.put("PEAK_CAPACITY", "高峰时段不超过近90天历史高峰");
        RULES.put("MONTH_TARGET", "月度目标完成率 100%");

        register("OV_FLOW_TREND", "overview", "info",
                "客流 {pct}% {trendWord}", "较昨日 {diff} 人次", null, null);
        register("OV_DIM_LOW", "overview", "warn",
                "{name} {v} 分偏低——{reason}，{comment}", "{name}低于参考值 {ref} 分", "SCORE_GRADE", null);
        register("OV_DIM_OK", "overview", "good",
                "{name} {v} 分达标——{reason}，{comment}", "{name}达到参考值 {ref} 分", "SCORE_GRADE", null);
        register("OV_COMMENT_MULTI", "overview", "info", "有多个维度未达标", "", null, null);
        register("OV_COMMENT_ONE", "overview", "info", "{name} 是唯一未达标项", "", null, null);
        register("OV_COMMENT_ALL", "overview", "info", "各项均达标", "", null, null);

        register("DAY_SUM_FLOW", "period_day", "{kpiLevel}",
                "今日进入 {inflow} 人次，高峰 {peakVal} 人/时（{peakHour}）",
                "较昨日 {pct}% · 近30天日均 {ref30} 人次/日", "KPI_GRADE", null);
        register("DAY_SUM_PEAK", "period_day", "{capLevel}",
                "最忙在 {peakHour}，进入 {peakVal} 人",
                "这一小时占全天 {share}% · 近90天历史高峰 {histPeak} 人/时", "PEAK_CAPACITY", null);
        register("DAY_SUM_ALARM", "period_day", "{alarmLevel}",
                "今日告警 {total} 条（排队预警 {gather} · 重点区域防护 {invade}）",
                "告警由摄像头算法自动识别统计，越少越好", "ALARM_GRADE", null);
        register("DAY_SUM_SCORE", "period_day", "{scoreLevel}",
                "综合评分 {total} 分，客流规模分 {traffic} · 告警健康分 {alarm}",
                "客流规模 60% + 告警健康 40% 的固定规则计算", "SCORE_CALC", null);
        register("DAY_CMP_FLOW", "period_day", "info",
                "进入 {cur} 人次，较{baseLabel}{upDown} {diff} 人次（{pct}%）",
                "离开 {out} 人次 · 高峰 {peakHour} {peakVal} 人/时 · 告警 {alarm} 条", "FLOW_FLAP", null);
        register("DAY_ALARM", "period_day", "{alarmLevel}",
                "今日告警 {total} 条，其中排队预警 {gather} 条、重点区域防护 {invade} 条",
                "排队预警与重点区域防护由摄像头算法自动识别统计，告警越少说明现场秩序越稳定",
                "ALARM_GRADE", null);
        register("RANGE_ALARM", "period_week|period_month|period_year", "{alarmLevel}",
                "本期告警合计 {total} 条，日均 {avg} 条，其中排队预警 {gather} 条、重点区域防护 {invade} 条",
                "排队预警与重点区域防护由摄像头算法自动识别统计，告警越少说明现场秩序越稳定",
                "ALARM_GRADE", null);

        register("WEEK_WORK_WEEKEND", "period_week", "info",
                "周末日均 {we} 人，工作日日均 {wd} 人，{side} {diff} 人",
                "本周高峰出现在 {peakDay}（{peak} 人次），高峰时段 {peakHour} 起", "WEEKEND_VS_WORK", null);
        register("WEEK_ALARM_TREND", "period_week", "info",
                "本周告警总数 {total} 条（上周 {prev} 条），{trendWord} {delta} 条；工作日与周末客流比为 {ratio} : 1",
                "周内客流分布{weekDir}", "ALARM_GRADE", null);

        register("MONTH_SEG", "period_month", "info",
                "上旬日均 {first} 人、下旬日均 {last} 人", "旬度客流{segDir}", "SEG_FLAP", null);
        register("MONTH_TARGET", "period_month", "{targetLevel}",
                "本月累计 {cur} 人次，目标 {target} 人次，达成率 {ach}%",
                "日均 {avg} 人次，较上月 {pct}% · 高峰日 {peakDay}", "MONTH_TARGET", null);

        register("YEAR_PEAK", "period_year", "info",
                "最旺月 {peakM} 月（{peak} 人次），最淡月 {lowM} 月（{low} 人次）",
                "全年日均 {avg} 人次 · 告警日均 {alarmAvg} 条", "PEAK_RATIO", null);

        register("CMP_STORE_FLOW", "compare_store", "info",
                "{win} 本期进入 {winIn} 人次，较 {lose} 多 {diff} 人次；综合评分 {winScore} 分，{cmp} {lose}（{loseScore} 分）",
                "对比周期 {days} 天 · 客流规模分 {winTraffic} : {loseTraffic} · 告警健康分 {winAlarmScore} : {loseAlarmScore}",
                "SCORE_CALC", null);
        register("CMP_STORE_ALARM", "compare_store", "info",
                "{best} 本期告警更少（{less} 条 vs {more} 条），告警越少说明现场秩序越稳定",
                "本期告警累计口径", "ALARM_GRADE", null);

        register("HOLI_PEAK", "holiday", "{peakLevel}",
                "节假日日均进入 {holi} 人次，较工作日{holiDir} {holiDiff}%，高峰时段在 {peakHour}",
                "节假日 {holiDays} 天与工作日 {workDays} 天逐时均值对比", "HOLI_VS_WORK", null);
        register("HOLI_EXTREME", "holiday", "info",
                "最强节假日为 {best}，总进入 {bestIn} 人次（同比 {bestPct}%）；最弱为 {worst}，总进入 {worstIn} 人次，仅为最强节假日的 {ratio}%",
                "{year} 年共 {holiDays} 个法定节假日逐项对比", "HOLI_VS_WORK", null);
        register("HOLI_VS_WORKDAY", "holiday", "info",
                "节假日日均 {holi} 人次，较平日{holiDir} {holiDiff}%；节假日告警日均 {holiAlarm} 条，平日 {workAlarm} 条",
                "节假日 {holiDays} 天 vs 平日 {workDays} 天", "HOLI_VS_WORK", null);

        register("AREA_FUTURE", "area_compare", "warn",
                "当前版本 已支持入口摄像机的客流统计，区域级客流数据需升级接入",
                "完整区域对比将在后续版本提供", null,
                "依赖设备：店内每路摄像头接入并配置区域划分；依赖算法：区域客流分块统计、排队超时统计（后续版本开放）");
    }

    @Resource
    private ReportScoreCalculator scoreCalculator;

    public List<ReportAnalysisVO> buildOverview(ReportOverviewVO vo) {
        List<ReportAnalysisVO> list = new ArrayList<>();
        if (vo == null) {
            return list;
        }
        if (vo.getCompareInflowPct() != null) {
            boolean up = vo.getCompareInflowPct() >= 0;
            list.add(statement("OV_FLOW_TREND", null, null, params(
                    "pct", signedOne(vo.getCompareInflowPct()),
                    "trendWord", up ? "表现良好" : "有所回落",
                    "diff", intStr(vo.getCompareInflowDiff() == null
                            ? null : Math.abs(vo.getCompareInflowDiff())))));
        }

        List<Dimension> dimensions = new ArrayList<>();
        if (vo.getFlowScore() != null) {
            dimensions.add(new Dimension("客流规模", vo.getFlowScore(),
                    "今日进入 " + intStr(vo.getTodayInflow()) + " 人次、高峰 "
                            + intStr(vo.getPeakVal()) + " 人/小时（" + safe(vo.getPeakHour()) + "）"));
        }
        if (vo.getAlarmHealthScore() != null) {
            dimensions.add(new Dimension("告警健康", vo.getAlarmHealthScore(),
                    "今日客流模块告警共 " + intStr(vo.getTodayAlarmTotal()) + " 条（排队预警 "
                            + intStr(vo.getQueueAlarmCount()) + "、重点区域 " + intStr(vo.getAreaAlarmCount()) + "）"));
        }
        if (vo.getTotalScore() != null) {
            dimensions.add(new Dimension("综合评分", vo.getTotalScore(),
                    "按客流规模 60% + 告警健康 40% 的固定规则计算"));
        }
        if (!dimensions.isEmpty()) {
            Dimension worst = dimensions.get(0);
            int below = 0;
            for (Dimension dimension : dimensions) {
                if (dimension.value < worst.value) {
                    worst = dimension;
                }
                if (dimension.value < 75) {
                    below++;
                }
            }
            String commentCode = below > 1 ? "OV_COMMENT_MULTI"
                    : (below == 1 ? "OV_COMMENT_ONE" : "OV_COMMENT_ALL");
            String comment = statement(commentCode, null, null, params("name", worst.name)).getText();
            list.add(statement(worst.value < 75 ? "OV_DIM_LOW" : "OV_DIM_OK", null, null, params(
                    "name", worst.name,
                    "v", String.valueOf(worst.value),
                    "reason", worst.reason,
                    "comment", comment,
                    "ref", "75")));
        }
        return list;
    }

    public List<ReportAnalysisVO> buildPeriod(ReportPeriodVO vo) {
        List<ReportAnalysisVO> list = new ArrayList<>();
        if (vo == null || vo.getPeriod() == null) {
            return list;
        }
        if ("day".equals(vo.getPeriod())) {
            appendDay(list, vo);
        } else if ("week".equals(vo.getPeriod())) {
            appendWeek(list, vo);
        } else if ("month".equals(vo.getPeriod())) {
            appendMonth(list, vo);
        } else if ("year".equals(vo.getPeriod())) {
            appendYear(list, vo);
        }
        appendRangeAlarm(list, vo);
        return list;
    }

    public List<ReportAnalysisVO> buildStoreCompare(ReportStoreCompareVO vo) {
        List<ReportAnalysisVO> list = new ArrayList<>();
        if (vo == null || Boolean.TRUE.equals(vo.getForbidden())
                || vo.getStoreA() == null || vo.getStoreB() == null) {
            return list;
        }
        ReportStoreCompareItemVO a = vo.getStoreA();
        ReportStoreCompareItemVO b = vo.getStoreB();
        if (a.getInflowTotal() == null && b.getInflowTotal() == null) {
            return list;
        }
        boolean aWin = nvl(a.getInflowTotal()) >= nvl(b.getInflowTotal());
        ReportStoreCompareItemVO win = aWin ? a : b;
        ReportStoreCompareItemVO lose = aWin ? b : a;
        String winName = storeName(win, "门店A");
        String loseName = storeName(lose, "门店B");
        String cmp = nvl(win.getTotalScore()) >= nvl(lose.getTotalScore()) ? "高于" : "低于";
        int diff = Math.abs(nvl(win.getInflowTotal()) - nvl(lose.getInflowTotal()));
        list.add(statement("CMP_STORE_FLOW", null, null, params(
                "win", winName,
                "winIn", intStr(win.getInflowTotal()),
                "lose", loseName,
                "diff", String.valueOf(diff),
                "winScore", intStr(win.getTotalScore()),
                "cmp", cmp,
                "loseScore", intStr(lose.getTotalScore()),
                "days", intStr(vo.getDays()),
                "winTraffic", intStr(win.getFlowScore()),
                "loseTraffic", intStr(lose.getFlowScore()),
                "winAlarmScore", intStr(win.getAlarmHealthScore()),
                "loseAlarmScore", intStr(lose.getAlarmHealthScore()))));

        if (a.getAlarmTotal() != null && b.getAlarmTotal() != null) {
            ReportStoreCompareItemVO best = a.getAlarmTotal() <= b.getAlarmTotal() ? a : b;
            ReportStoreCompareItemVO more = best == a ? b : a;
            list.add(statement("CMP_STORE_ALARM", null, null, params(
                    "best", storeName(best, "门店A"),
                    "less", intStr(best.getAlarmTotal()),
                    "more", intStr(more.getAlarmTotal()))));
        }
        return list;
    }

    public List<ReportAnalysisVO> buildHoliday(ReportHolidayVO vo) {
        List<ReportAnalysisVO> list = new ArrayList<>();
        if (vo == null) {
            return list;
        }
        if (vo.getHolidayDailyAvgInflow() != null && vo.getWorkdayDailyAvgInflow() != null) {
            String holiDir = vo.getHolidayDailyAvgInflow() >= vo.getWorkdayDailyAvgInflow() ? "高" : "低";
            String holiDiff = vo.getDiffRate() == null ? "—" : one(Math.abs(vo.getDiffRate()));
            String peakLevel = vo.getDiffRate() != null && Math.abs(vo.getDiffRate()) >= 15 ? "warn" : "ok";
            list.add(statement("HOLI_PEAK", null, peakLevel, params(
                    "holi", intStr(vo.getHolidayDailyAvgInflow()),
                    "holiDir", holiDir,
                    "holiDiff", holiDiff,
                    "peakHour", safe(vo.getHolidayPeakHour()),
                    "holiDays", intStr(vo.getHolidayDays()),
                    "workDays", intStr(vo.getWorkDays()))));
        }
        if (vo.getFestivals() != null && !vo.getFestivals().isEmpty()) {
            ReportHolidayFestivalVO best = null;
            ReportHolidayFestivalVO worst = null;
            for (ReportHolidayFestivalVO festival : vo.getFestivals()) {
                if (festival.getInflowTotal() == null) {
                    continue;
                }
                if (best == null || festival.getInflowTotal() > best.getInflowTotal()) {
                    best = festival;
                }
                if (worst == null || festival.getInflowTotal() < worst.getInflowTotal()) {
                    worst = festival;
                }
            }
            if (best != null) {
                String ratio = best.getInflowTotal() != null && best.getInflowTotal() > 0
                        ? one(worst.getInflowTotal() * 100.0 / best.getInflowTotal()) : "—";
                list.add(statement("HOLI_EXTREME", null, null, params(
                        "best", best.getName(),
                        "bestIn", intStr(best.getInflowTotal()),
                        "bestPct", best.getYoyPct() == null ? "—" : one(best.getYoyPct()),
                        "worst", worst.getName(),
                        "worstIn", intStr(worst.getInflowTotal()),
                        "ratio", ratio,
                        "year", intStr(vo.getYear()),
                        "holiDays", intStr(vo.getHolidayDays()))));
            }
        }
        if (vo.getHolidayDailyAvgInflow() != null && vo.getWorkdayDailyAvgInflow() != null) {
            String holiDir = vo.getHolidayDailyAvgInflow() >= vo.getWorkdayDailyAvgInflow() ? "高" : "低";
            String holiDiff = vo.getDiffRate() == null ? "—" : one(Math.abs(vo.getDiffRate()));
            list.add(statement("HOLI_VS_WORKDAY", null, null, params(
                    "holi", intStr(vo.getHolidayDailyAvgInflow()),
                    "holiDir", holiDir,
                    "holiDiff", holiDiff,
                    "holiAlarm", one(vo.getHolidayAlarmDailyAvg()),
                    "workAlarm", one(vo.getWorkdayAlarmDailyAvg()),
                    "holiDays", intStr(vo.getHolidayDays()),
                    "workDays", intStr(vo.getWorkDays()))));
        }
        return list;
    }

    public List<ReportAnalysisVO> buildArea() {
        return Collections.singletonList(statement("AREA_FUTURE", null, null, new HashMap<String, String>()));
    }

    private void appendDay(List<ReportAnalysisVO> list, ReportPeriodVO vo) {
        if (vo.getInflowTotal() != null) {
            Grade kpi = kpiGrade(vo.getInflowTotal(), vo.getRef30());
            String pct = vo.getCompare() == null ? "—" : signedOne(vo.getCompare().getInflowPct());
            list.add(statement("DAY_SUM_FLOW", null, kpi == null ? null : kpi.level, params(
                    "inflow", intStr(vo.getInflowTotal()),
                    "peakVal", intStr(vo.getPeakVal()),
                    "peakHour", safe(vo.getPeakHour()),
                    "pct", pct,
                    "ref30", intStr(vo.getRef30()))));
        }
        if (vo.getPeakVal() != null) {
            String capLevel = vo.getHistPeak() != null && vo.getPeakVal() > vo.getHistPeak() ? "bad" : "ok";
            String share = vo.getInflowTotal() != null && vo.getInflowTotal() > 0
                    ? one(vo.getPeakVal() * 100.0 / vo.getInflowTotal()) : "—";
            list.add(statement("DAY_SUM_PEAK", null, capLevel, params(
                    "peakHour", safe(vo.getPeakHour()),
                    "peakVal", intStr(vo.getPeakVal()),
                    "share", share,
                    "histPeak", intStr(vo.getHistPeak()))));
        }
        if (vo.getAlarmTotal() != null) {
            ReportScoreCalculator.Grade alarmGrade = scoreCalculator.alarmGrade(vo.getAlarmTotal());
            list.add(statement("DAY_SUM_ALARM", null, alarmGrade == null ? null : alarmGrade.getLevel(), params(
                    "total", intStr(vo.getAlarmTotal()),
                    "gather", intStr(vo.getQueueAlarmCount()),
                    "invade", intStr(vo.getAreaAlarmCount()))));
        }
        if (vo.getTotalScore() != null) {
            ReportScoreCalculator.Grade scoreGrade = scoreCalculator.scoreGrade(vo.getTotalScore());
            list.add(statement("DAY_SUM_SCORE", null, scoreGrade == null ? null : scoreGrade.getLevel(), params(
                    "total", intStr(vo.getTotalScore()),
                    "traffic", intStr(vo.getFlowScore()),
                    "alarm", intStr(vo.getAlarmHealthScore()))));
        }
        if (vo.getInflowTotal() != null && vo.getCompare() != null
                && vo.getCompare().getInflowTotal() != null) {
            int current = nvl(vo.getInflowTotal());
            int base = nvl(vo.getCompare().getInflowTotal());
            list.add(statement("DAY_CMP_FLOW", null, null, params(
                    "cur", intStr(vo.getInflowTotal()),
                    "baseLabel", "昨日",
                    "upDown", current >= base ? "多" : "少",
                    "diff", String.valueOf(Math.abs(current - base)),
                    "pct", vo.getCompare().getInflowPct() == null
                            ? "—" : one(Math.abs(vo.getCompare().getInflowPct())),
                    "out", intStr(vo.getOutflowTotal()),
                    "peakHour", safe(vo.getPeakHour()),
                    "peakVal", intStr(vo.getPeakVal()),
                    "alarm", intStr(vo.getAlarmTotal()))));
        }
        if (vo.getAlarmTotal() != null) {
            ReportScoreCalculator.Grade alarmGrade = scoreCalculator.alarmGrade(vo.getAlarmTotal());
            list.add(statement("DAY_ALARM", null, alarmGrade == null ? null : alarmGrade.getLevel(), params(
                    "total", intStr(vo.getAlarmTotal()),
                    "gather", intStr(vo.getQueueAlarmCount()),
                    "invade", intStr(vo.getAreaAlarmCount()))));
        }
    }

    private void appendWeek(List<ReportAnalysisVO> list, ReportPeriodVO vo) {
        if (vo.getWorkdayWeekend() != null && Boolean.TRUE.equals(vo.getWorkdayWeekend().getHasData())) {
            int weekend = nvl(vo.getWorkdayWeekend().getWeekendDailyAvg());
            int workday = nvl(vo.getWorkdayWeekend().getWorkdayDailyAvg());
            ReportDailyPointVO peak = peakDay(vo.getDailySeries());
            String peakDay = peak == null ? "—" : MD.format(peak.getDate()) + " " + safe(peak.getWeekday());
            list.add(statement("WEEK_WORK_WEEKEND", null, null, params(
                    "we", intStr(vo.getWorkdayWeekend().getWeekendDailyAvg()),
                    "wd", intStr(vo.getWorkdayWeekend().getWorkdayDailyAvg()),
                    "side", weekend >= workday ? "高出" : "低于",
                    "diff", String.valueOf(Math.abs(weekend - workday)),
                    "peakDay", peakDay,
                    "peak", peak == null ? "—" : intStr(peak.getInflowTotal()),
                    "peakHour", peak == null ? "—" : safe(peak.getPeakHour()))));
        }
        if (vo.getAlarmTotal() != null && vo.getCompare() != null && vo.getCompare().getAlarmTotal() != null) {
            int previous = vo.getCompare().getAlarmTotal();
            String ratio = "—";
            if (vo.getWorkdayWeekend() != null && vo.getWorkdayWeekend().getWeekendDailyAvg() != null
                    && vo.getWorkdayWeekend().getWeekendDailyAvg() > 0
                    && vo.getWorkdayWeekend().getWorkdayDailyAvg() != null) {
                ratio = one(vo.getWorkdayWeekend().getWorkdayDailyAvg()
                        * 1.0 / vo.getWorkdayWeekend().getWeekendDailyAvg());
            }
            ReportDailyPointVO peak = peakDay(vo.getDailySeries());
            list.add(statement("WEEK_ALARM_TREND", null, null, params(
                    "total", intStr(vo.getAlarmTotal()),
                    "prev", intStr(previous),
                    "trendWord", vo.getAlarmTotal() <= previous ? "减少" : "增加",
                    "delta", String.valueOf(Math.abs(vo.getAlarmTotal() - previous)),
                    "ratio", ratio,
                    "weekDir", peak == null ? "" : "峰值集中在 " + MD.format(peak.getDate()))));
        }
    }

    private void appendMonth(List<ReportAnalysisVO> list, ReportPeriodVO vo) {
        if (vo.getSegmentRhythm() != null && Boolean.TRUE.equals(vo.getSegmentRhythm().getHasData())) {
            int first = nvl(vo.getSegmentRhythm().getFirstDecadeDailyAvg());
            int last = nvl(vo.getSegmentRhythm().getLastDecadeDailyAvg());
            list.add(statement("MONTH_SEG", null, null, params(
                    "first", intStr(vo.getSegmentRhythm().getFirstDecadeDailyAvg()),
                    "last", intStr(vo.getSegmentRhythm().getLastDecadeDailyAvg()),
                    "segDir", last > first ? "后段走强" : "前段更强")));
        }
        if (vo.getMonthTarget() != null && vo.getInflowTotal() != null) {
            ReportDailyPointVO peak = peakDay(vo.getDailySeries());
            list.add(statement("MONTH_TARGET", null,
                    vo.getMonthAchieveRate() != null && vo.getMonthAchieveRate() >= 100 ? "ok" : "warn", params(
                            "cur", intStr(vo.getInflowTotal()),
                            "target", intStr(vo.getMonthTarget()),
                            "ach", one(vo.getMonthAchieveRate()),
                            "avg", intStr(vo.getInflowDailyAvg()),
                            "pct", vo.getCompare() == null ? "—" : signedOne(vo.getCompare().getInflowPct()),
                            "peakDay", peak == null ? "—" : MD.format(peak.getDate()),
                            "gap", String.valueOf(Math.max(0, vo.getMonthTarget() - vo.getInflowTotal())))));
        }
    }

    private void appendYear(List<ReportAnalysisVO> list, ReportPeriodVO vo) {
        if (vo.getMonthlySeries() == null || vo.getMonthlySeries().isEmpty()) {
            return;
        }
        ReportMonthlyPointVO peak = null;
        ReportMonthlyPointVO low = null;
        for (ReportMonthlyPointVO month : vo.getMonthlySeries()) {
            if (month.getInflowTotal() == null) {
                continue;
            }
            if (peak == null || month.getInflowTotal() > peak.getInflowTotal()) {
                peak = month;
            }
            if (low == null || month.getInflowTotal() < low.getInflowTotal()) {
                low = month;
            }
        }
        if (peak != null) {
            list.add(statement("YEAR_PEAK", null, null, params(
                    "peakM", intStr(peak.getMonth()),
                    "peak", intStr(peak.getInflowTotal()),
                    "lowM", intStr(low.getMonth()),
                    "low", intStr(low.getInflowTotal()),
                    "avg", intStr(vo.getInflowDailyAvg()),
                    "alarmAvg", one(vo.getAlarmPeriodDailyAvg()))));
        }
    }

    private void appendRangeAlarm(List<ReportAnalysisVO> list, ReportPeriodVO vo) {
        if (vo.getAlarmTotal() == null || "day".equals(vo.getPeriod())) {
            return;
        }
        ReportScoreCalculator.Grade grade = scoreCalculator.alarmGradeByAvg(vo.getAlarmPeriodDailyAvg());
        list.add(statement("RANGE_ALARM", "period_" + vo.getPeriod(),
                grade == null ? null : grade.getLevel(), params(
                        "total", intStr(vo.getAlarmTotal()),
                        "avg", one(vo.getAlarmPeriodDailyAvg()),
                        "gather", intStr(vo.getQueueAlarmCount()),
                        "invade", intStr(vo.getAreaAlarmCount()))));
    }

    private ReportDailyPointVO peakDay(List<ReportDailyPointVO> series) {
        if (series == null) {
            return null;
        }
        ReportDailyPointVO peak = null;
        for (ReportDailyPointVO point : series) {
            if (point.getInflowTotal() == null) {
                continue;
            }
            if (peak == null || point.getInflowTotal() > peak.getInflowTotal()) {
                peak = point;
            }
        }
        return peak;
    }

    /**
     * KPI 基准判定：度来自 analysis-dict.js 的 KPI_GRADE（±6）。
     */
    private Grade kpiGrade(Integer value, Integer reference) {
        if (value == null || reference == null) {
            return null;
        }
        if (value >= reference + 6) {
            return new Grade("good", "优于基准");
        }
        if (value >= reference) {
            return new Grade("good", "达标");
        }
        if (value >= reference - 6) {
            return new Grade("warn", "接近基准");
        }
        return new Grade("bad", "需关注");
    }

    private ReportAnalysisVO statement(String code, String module, String level, Map<String, String> params) {
        Situation situation = SITUATIONS.get(code);
        ReportAnalysisVO vo = new ReportAnalysisVO();
        vo.setCode(code);
        if (situation == null) {
            vo.setLevel("info");
            vo.setLevelName(LEVEL_NAMES.get("info"));
            vo.setText("");
            vo.setBasis("");
            vo.setRule("");
            return vo;
        }
        String finalLevel = level != null ? level : fill(situation.level, params);
        vo.setModule(module != null ? module : situation.module);
        vo.setLevel(finalLevel);
        vo.setLevelName(LEVEL_NAMES.containsKey(finalLevel) ? LEVEL_NAMES.get(finalLevel) : "统计事实");
        vo.setText(fill(situation.text, params));
        vo.setBasis(fill(situation.basis, params));
        vo.setRule(situation.ruleText != null ? situation.ruleText : RULES.get(situation.ruleKey));
        return vo;
    }

    private static String fill(String template, Map<String, String> params) {
        if (template == null || template.isEmpty()) {
            return "";
        }
        Matcher matcher = PLACEHOLDER.matcher(template);
        StringBuffer buffer = new StringBuffer();
        while (matcher.find()) {
            String key = matcher.group(1);
            String value = params.get(key);
            matcher.appendReplacement(buffer, Matcher.quoteReplacement(value == null ? "—" : value));
        }
        matcher.appendTail(buffer);
        return buffer.toString();
    }

    private static Map<String, String> params(String... kv) {
        Map<String, String> map = new HashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            map.put(kv[i], kv[i + 1]);
        }
        return map;
    }

    private static String intStr(Integer value) {
        return value == null ? "—" : String.valueOf(value);
    }

    private static String one(Double value) {
        return value == null ? "—" : String.format(Locale.ROOT, "%.1f", value);
    }

    private static String one(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    private static String signedOne(Double value) {
        if (value == null) {
            return "—";
        }
        return (value >= 0 ? "+" : "") + String.format(Locale.ROOT, "%.1f", value);
    }

    private static String safe(String value) {
        return value == null || value.isEmpty() ? "—" : value;
    }

    private static int nvl(Integer value) {
        return value == null ? 0 : value;
    }

    private static String storeName(ReportStoreCompareItemVO item, String fallback) {
        return item.getStoreName() == null || item.getStoreName().isEmpty() ? fallback : item.getStoreName();
    }

    private static void register(String code, String module, String level, String text, String basis,
                                 String ruleKey, String ruleText) {
        SITUATIONS.put(code, new Situation(module, level, text, basis, ruleKey, ruleText));
    }

    private static class Situation {
        private final String module;
        private final String level;
        private final String text;
        private final String basis;
        private final String ruleKey;
        private final String ruleText;

        private Situation(String module, String level, String text, String basis,
                          String ruleKey, String ruleText) {
            this.module = module;
            this.level = level;
            this.text = text;
            this.basis = basis;
            this.ruleKey = ruleKey;
            this.ruleText = ruleText;
        }
    }

    private static class Dimension {
        private final String name;
        private final int value;
        private final String reason;

        private Dimension(String name, int value, String reason) {
            this.name = name;
            this.value = value;
            this.reason = reason;
        }
    }

    private static class Grade {
        private final String level;
        private final String name;

        private Grade(String level, String name) {
            this.level = level;
            this.name = name;
        }
    }
}
