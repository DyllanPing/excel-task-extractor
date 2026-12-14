package com.unicom.video_server.service.impl;

import com.unicom.handler.ServiceException;
import com.unicom.video_server.config.ReportDataProperties;
import com.unicom.video_server.dto.ReportAreaCompareQueryDTO;
import com.unicom.video_server.dto.ReportHolidayQueryDTO;
import com.unicom.video_server.dto.ReportOverviewQueryDTO;
import com.unicom.video_server.dto.ReportPeriodQueryDTO;
import com.unicom.video_server.dto.ReportStoreCompareQueryDTO;
import com.unicom.video_server.entity.ReportHolidayConfigEntity;
import com.unicom.video_server.entity.StoreEntity;
import com.unicom.video_server.service.ReportAlarmService;
import com.unicom.video_server.service.ReportAnalysisService;
import com.unicom.video_server.service.ReportHolidayService;
import com.unicom.video_server.service.ReportQueryService;
import com.unicom.video_server.service.ReportScoreCalculator;
import com.unicom.video_server.service.ReportStoreAccessChecker;
import com.unicom.video_server.service.ReportTrafficService;
import com.unicom.video_server.service.StoreService;
import com.unicom.video_server.vo.ReportAreaCompareVO;
import com.unicom.video_server.vo.ReportCompareRowVO;
import com.unicom.video_server.vo.ReportCompareVO;
import com.unicom.video_server.vo.ReportDailyPointVO;
import com.unicom.video_server.vo.ReportHolidayFestivalVO;
import com.unicom.video_server.vo.ReportHolidayVO;
import com.unicom.video_server.vo.ReportMonthlyPointVO;
import com.unicom.video_server.vo.ReportOverviewVO;
import com.unicom.video_server.vo.ReportPeriodVO;
import com.unicom.video_server.vo.ReportQuarterVO;
import com.unicom.video_server.vo.ReportRealtimeDynamicVO;
import com.unicom.video_server.vo.ReportSegmentRhythmVO;
import com.unicom.video_server.vo.ReportStoreAlarmDailyVO;
import com.unicom.video_server.vo.ReportStoreCompareItemVO;
import com.unicom.video_server.vo.ReportStoreCompareVO;
import com.unicom.video_server.vo.ReportTrafficDailyVO;
import com.unicom.video_server.vo.ReportWorkdayWeekendVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
public class ReportQueryServiceImpl implements ReportQueryService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final LocalDate MIN_QUERY_DATE = LocalDate.of(2025, 1, 1);
    private static final int HOURS_PER_DAY = 24;
    private static final int REF_LOAD_DAYS = 90;
    private static final int DEFAULT_COMPARE_DAYS = 31;
    private static final String[] WEEKDAY_NAMES = {"周一", "周二", "周三", "周四", "周五", "周六", "周日"};

    @Resource
    private ReportTrafficService reportTrafficService;

    @Resource
    private ReportAlarmService reportAlarmService;

    @Resource
    private ReportScoreCalculator scoreCalculator;

    @Resource
    private ReportAnalysisService analysisService;

    @Resource
    private ReportHolidayService reportHolidayService;

    @Resource
    private ReportStoreAccessChecker storeAccessChecker;

    @Resource
    private StoreService storeService;

    @Resource
    private ReportDataProperties reportDataProperties;

    @Override
    public ReportOverviewVO getOverview(ReportOverviewQueryDTO dto) {
        storeAccessChecker.check(dto.getStoreId());
        LocalDate today = LocalDate.now(ZONE);
        LocalDate date = dto.getDate() == null ? today : dto.getDate();
        ReportOverviewVO vo = new ReportOverviewVO();
        vo.setStoreId(dto.getStoreId());
        vo.setStoreName(storeName(dto.getStoreId()));
        vo.setDate(date);
        vo.setWeekday(weekday(date));
        vo.setIsHoliday(reportHolidayService.isHoliday(date));
        vo.setRealtimeDynamics(new ArrayList<ReportRealtimeDynamicVO>());
        vo.setAnalysis(new ArrayList<>());

        if (date.isBefore(MIN_QUERY_DATE)) {
            return emptyOverview(vo, "超出可查询范围");
        }
        if (date.isAfter(today)) {
            return emptyOverview(vo, "查询日期晚于今天");
        }
        if (date.isBefore(reportDataProperties.getStartDate())) {
            return emptyOverview(vo, "历史数据未接入");
        }

        DailyData current = loadDaily(dto.getStoreId(), date, date).get(0);
        Integer inflow = current.hasTraffic() ? current.getTraffic().getInflowTotal() : null;
        Integer outflow = current.hasTraffic() ? current.getTraffic().getOutflowTotal() : null;
        Integer alarmTotal = current.hasAlarm() ? current.getAlarm().getAlarmTotal() : null;

        vo.setTodayInflow(inflow);
        vo.setTodayOutflow(outflow);
        vo.setNetFlow(net(inflow, outflow));
        vo.setPeakVal(current.hasTraffic() ? current.getTraffic().getPeakVal() : null);
        vo.setPeakHour(current.hasTraffic() ? current.getTraffic().getPeakHour() : null);
        vo.setLastHourInflow(lastHourInflow(current.getTraffic()));
        vo.setTodayAlarmTotal(alarmTotal);
        vo.setQueueAlarmCount(current.hasAlarm() ? current.getAlarm().getQueueAlarmCount() : null);
        vo.setAreaAlarmCount(current.hasAlarm() ? current.getAlarm().getAreaAlarmCount() : null);
        vo.setFlowScore(current.getFlowScore());
        vo.setAlarmHealthScore(current.getAlarmHealthScore());
        vo.setTotalScore(current.getTotalScore());
        vo.setScoreGrade(current.getScoreGrade());
        vo.setScoreGradeLevel(current.getScoreGradeLevel());
        vo.setAlarmGrade(current.getAlarmGrade());
        vo.setAlarmGradeLevel(current.getAlarmGradeLevel());
        if (current.getReference() != null) {
            vo.setRef30(current.getReference().getRef30());
            vo.setHistPeak(current.getReference().getHistPeak());
            vo.setSampleDays30(current.getReference().getSampleDays30());
            vo.setSampleDays90(current.getReference().getSampleDays90());
        }
        vo.setRealtimeDynamics(realtimeDynamics(current.getTraffic()));

        if (!date.minusDays(1).isBefore(MIN_QUERY_DATE)) {
            DailyData yesterday = loadDaily(dto.getStoreId(), date.minusDays(1), date.minusDays(1)).get(0);
            Integer previous = yesterday.hasTraffic() ? yesterday.getTraffic().getInflowTotal() : null;
            if (previous != null && inflow != null) {
                int diff = inflow - previous;
                vo.setCompareInflowDiff(diff);
                if (previous > 0) {
                    vo.setCompareInflowPct(round1(diff * 100.0 / previous));
                }
            }
        }

        boolean hasData = current.hasTraffic() || current.hasAlarm();
        vo.setHasData(hasData);
        if (!hasData) {
            String reason = current.getTraffic() == null ? null : current.getTraffic().getEmptyReason();
            vo.setEmptyReason(reason == null || reason.isEmpty() ? "无数据" : reason);
        }
        vo.setAnalysis(analysisService.buildOverview(vo));
        return vo;
    }

    @Override
    public ReportPeriodVO getPeriod(ReportPeriodQueryDTO dto) {
        storeAccessChecker.check(dto.getStoreId());
        String period = dto.getPeriod() == null ? "" : dto.getPeriod().trim().toLowerCase(Locale.ROOT);
        LocalDate today = LocalDate.now(ZONE);
        LocalDate anchor = dto.getDate() == null ? today : dto.getDate();
        DateRange range = resolveRange(period, anchor);

        ReportPeriodVO vo = new ReportPeriodVO();
        vo.setStoreId(dto.getStoreId());
        vo.setStoreName(storeName(dto.getStoreId()));
        vo.setPeriod(period);
        vo.setStartDate(range.start);
        vo.setEndDate(range.end);
        vo.setDailySeries(new ArrayList<ReportDailyPointVO>());
        vo.setMonthlySeries(new ArrayList<ReportMonthlyPointVO>());
        vo.setQuarterCompare(new ArrayList<ReportQuarterVO>());
        vo.setAnalysis(new ArrayList<>());

        if (range.end.isBefore(MIN_QUERY_DATE)) {
            return emptyPeriod(vo, "超出可查询范围");
        }
        if (range.start.isAfter(today)) {
            return emptyPeriod(vo, "查询日期晚于今天");
        }
        if (range.end.isBefore(reportDataProperties.getStartDate())) {
            return emptyPeriod(vo, "历史数据未接入");
        }

        List<DailyData> days = loadDaily(dto.getStoreId(), range.start, range.end);
        Set<LocalDate> holidayDates = holidayDatesForRange(range.start, range.end);
        PeriodAggregate aggregate = aggregate(days, !"day".equals(period));

        vo.setHasData(aggregate.dataDays > 0 || aggregate.alarmValidDays > 0);
        if (!vo.getHasData()) {
            vo.setEmptyReason("无数据");
        }
        vo.setInflowTotal(aggregate.inflowTotal);
        vo.setOutflowTotal(aggregate.outflowTotal);
        vo.setNetFlow(net(aggregate.inflowTotal, aggregate.outflowTotal));
        vo.setPeakVal(aggregate.peakVal);
        vo.setPeakHour(aggregate.peakHour);
        vo.setInflowDailyAvg(aggregate.inflowDailyAvg);
        vo.setDataDays(aggregate.dataDays);
        vo.setQueueAlarmCount(aggregate.queueAlarmCount);
        vo.setAreaAlarmCount(aggregate.areaAlarmCount);
        vo.setAlarmTotal(aggregate.alarmTotal);
        vo.setAlarmPeriodDailyAvg(aggregate.alarmPeriodDailyAvg);
        vo.setAlarmValidDays(aggregate.alarmValidDays);
        vo.setFlowScore(aggregate.flowScore);
        vo.setAlarmHealthScore(aggregate.alarmHealthScore);
        vo.setTotalScore(aggregate.totalScore);
        vo.setScoreGrade(aggregate.scoreGrade);
        vo.setScoreGradeLevel(aggregate.scoreGradeLevel);
        vo.setAlarmGrade(aggregate.alarmGrade);
        vo.setAlarmGradeLevel(aggregate.alarmGradeLevel);

        LocalDate referenceDate = range.end.isAfter(today) ? today : range.end;
        DailyData referenceDay = findDay(days, referenceDate);
        if (referenceDay != null && referenceDay.getReference() != null) {
            vo.setRef30(referenceDay.getReference().getRef30());
            vo.setHistPeak(referenceDay.getReference().getHistPeak());
            vo.setSampleDays30(referenceDay.getReference().getSampleDays30());
            vo.setSampleDays90(referenceDay.getReference().getSampleDays90());
        }
        if ("month".equals(period)) {
            DailyData firstDay = days.isEmpty() ? null : days.get(0);
            Integer refAtFirst = firstDay == null || firstDay.getReference() == null
                    ? null : firstDay.getReference().getRef30();
            Integer target = scoreCalculator.monthTarget(refAtFirst, range.start.lengthOfMonth());
            vo.setMonthTarget(target);
            vo.setMonthAchieveRate(scoreCalculator.monthAchieveRate(aggregate.inflowTotal, target));
        }

        ReportCompareVO compare = buildCompare(dto.getStoreId(), period, range);
        fillCompareDelta(compare, aggregate.inflowTotal, aggregate.alarmTotal);
        vo.setCompare(compare);

        if ("day".equals(period)) {
            DailyData day = days.isEmpty() ? null : days.get(0);
            vo.setHourlyInflow(day == null ? emptyHourly() : hourly(day.getTraffic(), true));
            vo.setHourlyOutflow(day == null ? emptyHourly() : hourly(day.getTraffic(), false));
        } else {
            vo.setHourlyInflow(averageHourly(days, true));
            vo.setHourlyOutflow(averageHourly(days, false));
            vo.setDailySeries(buildDailySeries(days, holidayDates));
        }
        if ("week".equals(period)) {
            vo.setWorkdayWeekend(buildWorkdayWeekend(days));
        }
        if ("month".equals(period)) {
            vo.setSegmentRhythm(buildSegmentRhythm(days, range.start));
        }
        if ("year".equals(period)) {
            vo.setMonthlySeries(buildMonthlySeries(days, range.start.getYear()));
            vo.setQuarterCompare(buildQuarterCompare(days));
        }
        vo.setAnalysis(analysisService.buildPeriod(vo));
        return vo;
    }

    @Override
    public ReportHolidayVO getHoliday(ReportHolidayQueryDTO dto) {
        storeAccessChecker.check(dto.getStoreId());
        LocalDate today = LocalDate.now(ZONE);
        int year = dto.getYear() == null ? today.getYear() : dto.getYear();
        String view = dto.getView() == null ? "holiday" : dto.getView().trim().toLowerCase(Locale.ROOT);
        if (!"holiday".equals(view) && !"workday".equals(view)) {
            throw new ServiceException("view 仅支持 holiday/workday");
        }

        ReportHolidayVO vo = new ReportHolidayVO();
        vo.setStoreId(dto.getStoreId());
        vo.setStoreName(storeName(dto.getStoreId()));
        vo.setYear(year);
        vo.setView(view);
        vo.setFestivals(new ArrayList<ReportHolidayFestivalVO>());
        vo.setAnalysis(new ArrayList<>());

        LocalDate yearStart = LocalDate.of(year, 1, 1);
        LocalDate yearEnd = LocalDate.of(year, 12, 31);
        if (yearEnd.isBefore(MIN_QUERY_DATE)) {
            return emptyHoliday(vo, "超出可查询范围");
        }
        if (yearStart.isAfter(today)) {
            return emptyHoliday(vo, "查询日期晚于今天");
        }
        if (yearEnd.isBefore(reportDataProperties.getStartDate())) {
            return emptyHoliday(vo, "历史数据未接入");
        }

        List<ReportHolidayConfigEntity> configs = reportHolidayService.listByYear(year);
        if (configs.isEmpty()) {
            return emptyHoliday(vo, "节假日配置缺失");
        }
        Set<LocalDate> holidayDates = expandHolidayDates(configs);
        Set<LocalDate> adjustWorkdays = expandAdjustWorkdays(configs);

        LocalDate loadStart = LocalDate.of(year - 1, 1, 1);
        if (loadStart.isBefore(MIN_QUERY_DATE)) {
            loadStart = MIN_QUERY_DATE;
        }
        List<DailyData> all = loadDaily(dto.getStoreId(), loadStart, yearEnd);
        List<DailyData> currentYear = filterYear(all, year, today);
        List<DailyData> previousYear = filterYear(all, year - 1, today);

        GroupStats holidayStats = new GroupStats();
        GroupStats workdayStats = new GroupStats();
        for (DailyData day : currentYear) {
            if (holidayDates.contains(day.getDate())) {
                holidayStats.add(day);
            } else if (isWorkday(day.getDate(), adjustWorkdays)) {
                workdayStats.add(day);
            }
        }

        vo.setHolidayDays(holidayStats.days);
        vo.setWorkDays(workdayStats.days);
        vo.setHolidayDailyAvgInflow(holidayStats.dailyAvgInflow());
        vo.setWorkdayDailyAvgInflow(workdayStats.dailyAvgInflow());
        vo.setDiffRate(diffRate(holidayStats.dailyAvgInflow(), workdayStats.dailyAvgInflow()));
        vo.setHolidayPeakHour(holidayStats.peakHour());
        vo.setHolidayPeakVal(holidayStats.peakVal());
        vo.setHolidayAlarmTotal(holidayStats.alarmSum == 0 && holidayStats.alarmDays == 0
                ? null : (int) holidayStats.alarmSum);
        vo.setHolidayAlarmDailyAvg(holidayStats.dailyAvgAlarm());
        vo.setWorkdayAlarmDailyAvg(workdayStats.dailyAvgAlarm());
        vo.setHolidayHourlyInflow(holidayStats.hourlyAvg());
        vo.setWorkdayHourlyInflow(workdayStats.hourlyAvg());

        vo.setFestivals(buildFestivals(configs, year, currentYear, previousYear, today));
        vo.setCompareYoY(buildHolidayYoY(year, all, today));
        vo.setHasData(holidayStats.inflowDays > 0 || workdayStats.inflowDays > 0
                || holidayStats.alarmDays > 0 || workdayStats.alarmDays > 0);
        if (!vo.getHasData()) {
            vo.setEmptyReason("无数据");
        }
        vo.setAnalysis(analysisService.buildHoliday(vo));
        return vo;
    }

    @Override
    public ReportStoreCompareVO getStoreCompare(ReportStoreCompareQueryDTO dto) {
        LocalDate today = LocalDate.now(ZONE);
        LocalDate end = dto.getEndDate() == null ? today : dto.getEndDate();
        if (end.isAfter(today)) {
            end = today;
        }
        LocalDate start = dto.getStartDate() == null ? end.minusDays(DEFAULT_COMPARE_DAYS - 1L) : dto.getStartDate();
        if (start.isBefore(MIN_QUERY_DATE)) {
            start = MIN_QUERY_DATE;
        }

        ReportStoreCompareVO vo = new ReportStoreCompareVO();
        vo.setStartDate(start);
        vo.setEndDate(end);
        vo.setDays(start.isAfter(end) ? 0 : (int) ChronoUnit.DAYS.between(start, end) + 1);
        vo.setForbidden(false);
        vo.setRows(new ArrayList<ReportCompareRowVO>());
        vo.setAnalysis(new ArrayList<>());

        if (end.isBefore(MIN_QUERY_DATE)) {
            vo.setEmptyReason("超出可查询范围");
            return vo;
        }
        if (start.isAfter(end)) {
            vo.setEmptyReason("开始日期不能晚于结束日期");
            return vo;
        }
        if (end.isBefore(reportDataProperties.getStartDate())) {
            vo.setEmptyReason("历史数据未接入");
            return vo;
        }
        if (!storeAccessChecker.canAccess(dto.getStoreAId())
                || !storeAccessChecker.canAccess(dto.getStoreBId())) {
            vo.setForbidden(true);
            vo.setEmptyReason("无权访问所选门店");
            return vo;
        }

        ReportStoreCompareItemVO storeA = buildCompareItem(dto.getStoreAId(), start, end);
        ReportStoreCompareItemVO storeB = buildCompareItem(dto.getStoreBId(), start, end);
        vo.setStoreA(storeA);
        vo.setStoreB(storeB);
        vo.setRows(buildCompareRows(storeA, storeB));
        vo.setAnalysis(analysisService.buildStoreCompare(vo));
        return vo;
    }

    @Override
    public ReportAreaCompareVO getAreaCompare(ReportAreaCompareQueryDTO dto) {
        storeAccessChecker.check(dto.getStoreId());
        LocalDate today = LocalDate.now(ZONE);
        LocalDate date = dto.getDate() == null ? today : dto.getDate();

        ReportAreaCompareVO vo = new ReportAreaCompareVO();
        vo.setStoreId(dto.getStoreId());
        vo.setDate(date);
        vo.setPlaceholder(true);
        vo.setEntryHourlyInflow(emptyHourly());
        vo.setEntryHourlyOutflow(emptyHourly());
        vo.setDependencies(Arrays.asList(
                "店内每路摄像头接入并配置区域划分",
                "区域客流分块统计、排队超时统计（后续版本开放）"));

        if (date.isBefore(MIN_QUERY_DATE)) {
            vo.setHasData(false);
            vo.setEmptyReason("超出可查询范围");
            vo.setAnalysis(analysisService.buildArea());
            return vo;
        }
        if (date.isAfter(today)) {
            vo.setHasData(false);
            vo.setEmptyReason("查询日期晚于今天");
            vo.setAnalysis(analysisService.buildArea());
            return vo;
        }
        if (date.isBefore(reportDataProperties.getStartDate())) {
            vo.setHasData(false);
            vo.setEmptyReason("历史数据未接入");
            vo.setAnalysis(analysisService.buildArea());
            return vo;
        }

        DailyData day = loadDaily(dto.getStoreId(), date, date).get(0);
        if (day.hasTraffic()) {
            vo.setEntryHourlyInflow(hourly(day.getTraffic(), true));
            vo.setEntryHourlyOutflow(hourly(day.getTraffic(), false));
            vo.setHasData(true);
        } else {
            vo.setHasData(false);
            vo.setEmptyReason("无数据");
        }
        vo.setAnalysis(analysisService.buildArea());
        return vo;
    }

    // ------------------------------------------------------------------
    // 数据读取与聚合
    // ------------------------------------------------------------------

    private List<DailyData> loadDaily(Long storeId, LocalDate from, LocalDate to) {
        LocalDate today = LocalDate.now(ZONE);
        LocalDate dataEnd = to.isAfter(today) ? today : to;
        LocalDate loadStart = from.minusDays(REF_LOAD_DAYS);
        if (loadStart.isBefore(MIN_QUERY_DATE)) {
            loadStart = MIN_QUERY_DATE;
        }

        List<ReportTrafficDailyVO> trafficRows = Collections.emptyList();
        if (!from.isAfter(today) && !loadStart.isAfter(dataEnd)) {
            trafficRows = reportTrafficService.listStoreTrafficDaily(storeId, loadStart, dataEnd);
        }
        Map<LocalDate, ReportTrafficDailyVO> trafficMap = new HashMap<>();
        for (ReportTrafficDailyVO row : trafficRows) {
            if (row.getStatDate() != null) {
                trafficMap.put(row.getStatDate(), row);
            }
        }
        Map<LocalDate, ReportStoreAlarmDailyVO> alarmMap = loadAlarmMap(storeId, from, to, today);

        List<DailyData> result = new ArrayList<>();
        for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
            DailyData day = new DailyData();
            day.setDate(date);
            if (!date.isAfter(today)) {
                day.setTraffic(trafficMap.get(date));
                day.setAlarm(alarmMap.get(date));
                day.setReference(scoreCalculator.reference(trafficRows, date));
                Integer inflow = day.hasTraffic() ? day.getTraffic().getInflowTotal() : null;
                Integer alarmTotal = day.hasAlarm() ? day.getAlarm().getAlarmTotal() : null;
                day.setFlowScore(scoreCalculator.flowScore(inflow,
                        day.getReference() == null ? null : day.getReference().getRef30()));
                day.setAlarmHealthScore(scoreCalculator.alarmHealthScore(alarmTotal));
                day.setTotalScore(scoreCalculator.totalScore(day.getFlowScore(), day.getAlarmHealthScore()));
                fillGrades(day, alarmTotal);
            }
            result.add(day);
        }
        return result;
    }

    private Map<LocalDate, ReportStoreAlarmDailyVO> loadAlarmMap(Long storeId, LocalDate from,
                                                                 LocalDate to, LocalDate today) {
        Map<LocalDate, ReportStoreAlarmDailyVO> map = new HashMap<>();
        LocalDate historyEnd = to.isBefore(today) ? to : today.minusDays(1);
        if (!from.isAfter(historyEnd)) {
            for (ReportStoreAlarmDailyVO row : reportAlarmService.listStoreAlarmDaily(storeId, from, historyEnd)) {
                if (row.getStatDate() != null) {
                    map.put(row.getStatDate(), row);
                }
            }
        }
        if (!today.isBefore(from) && !today.isAfter(to)) {
            map.put(today, reportAlarmService.getStoreAlarmDaily(storeId, today));
        }
        return map;
    }

    private void fillGrades(DailyData day, Integer alarmTotal) {
        ReportScoreCalculator.Grade scoreGrade = scoreCalculator.scoreGrade(day.getTotalScore());
        day.setScoreGrade(scoreGrade == null ? null : scoreGrade.getName());
        day.setScoreGradeLevel(scoreGrade == null ? null : scoreGrade.getLevel());
        ReportScoreCalculator.Grade alarmGrade = scoreCalculator.alarmGrade(alarmTotal);
        day.setAlarmGrade(alarmGrade == null ? null : alarmGrade.getName());
        day.setAlarmGradeLevel(alarmGrade == null ? null : alarmGrade.getLevel());
    }

    private PeriodAggregate aggregate(List<DailyData> days, boolean rangeAlarmGrade) {
        PeriodAggregate aggregate = new PeriodAggregate();
        long flowSum = 0;
        int flowCount = 0;
        long alarmScoreSum = 0;
        int alarmScoreCount = 0;
        long totalSum = 0;
        int totalCount = 0;

        for (DailyData day : days) {
            if (day.hasTraffic()) {
                aggregate.dataDays++;
                aggregate.inflowTotal = add(aggregate.inflowTotal, day.getTraffic().getInflowTotal());
                aggregate.outflowTotal = add(aggregate.outflowTotal, day.getTraffic().getOutflowTotal());
                if (day.getTraffic().getPeakVal() != null
                        && (aggregate.peakVal == null || day.getTraffic().getPeakVal() > aggregate.peakVal)) {
                    aggregate.peakVal = day.getTraffic().getPeakVal();
                    aggregate.peakHour = day.getTraffic().getPeakHour();
                }
            }
            if (day.hasAlarm()) {
                aggregate.alarmValidDays++;
                aggregate.queueAlarmCount = add(aggregate.queueAlarmCount, day.getAlarm().getQueueAlarmCount());
                aggregate.areaAlarmCount = add(aggregate.areaAlarmCount, day.getAlarm().getAreaAlarmCount());
                aggregate.alarmTotal = add(aggregate.alarmTotal, day.getAlarm().getAlarmTotal());
            }
            if (day.getFlowScore() != null) {
                flowSum += day.getFlowScore();
                flowCount++;
            }
            if (day.getAlarmHealthScore() != null) {
                alarmScoreSum += day.getAlarmHealthScore();
                alarmScoreCount++;
            }
            if (day.getTotalScore() != null) {
                totalSum += day.getTotalScore();
                totalCount++;
            }
        }

        if (aggregate.dataDays > 0 && aggregate.inflowTotal != null) {
            aggregate.inflowDailyAvg = (int) Math.round((double) aggregate.inflowTotal / aggregate.dataDays);
        }
        if (aggregate.alarmValidDays > 0 && aggregate.alarmTotal != null) {
            aggregate.alarmPeriodDailyAvg = round1(
                    aggregate.alarmTotal * 1.0 / aggregate.alarmValidDays);
        }
        aggregate.flowScore = flowCount == 0 ? null : (int) Math.round((double) flowSum / flowCount);
        aggregate.alarmHealthScore = alarmScoreCount == 0 ? null
                : (int) Math.round((double) alarmScoreSum / alarmScoreCount);
        aggregate.totalScore = totalCount == 0 ? null : (int) Math.round((double) totalSum / totalCount);

        ReportScoreCalculator.Grade scoreGrade = scoreCalculator.scoreGrade(aggregate.totalScore);
        aggregate.scoreGrade = scoreGrade == null ? null : scoreGrade.getName();
        aggregate.scoreGradeLevel = scoreGrade == null ? null : scoreGrade.getLevel();
        ReportScoreCalculator.Grade alarmGrade = rangeAlarmGrade
                ? scoreCalculator.alarmGradeByAvg(aggregate.alarmPeriodDailyAvg)
                : scoreCalculator.alarmGrade(aggregate.alarmTotal);
        aggregate.alarmGrade = alarmGrade == null ? null : alarmGrade.getName();
        aggregate.alarmGradeLevel = alarmGrade == null ? null : alarmGrade.getLevel();
        return aggregate;
    }

    private ReportCompareVO buildCompare(Long storeId, String period, DateRange current) {
        DateRange base = new DateRange();
        if ("day".equals(period)) {
            base.start = current.start.minusDays(1);
            base.end = current.end.minusDays(1);
        } else if ("week".equals(period)) {
            base.start = current.start.minusWeeks(1);
            base.end = current.end.minusWeeks(1);
        } else if ("month".equals(period)) {
            base.start = current.start.minusMonths(1).withDayOfMonth(1);
            base.end = base.start.withDayOfMonth(base.start.lengthOfMonth());
        } else {
            base.start = LocalDate.of(current.start.getYear() - 1, 1, 1);
            base.end = LocalDate.of(current.start.getYear() - 1, 12, 31);
        }

        ReportCompareVO vo = new ReportCompareVO();
        vo.setType(period);
        vo.setStartDate(base.start);
        vo.setEndDate(base.end);
        if (base.end.isBefore(MIN_QUERY_DATE)) {
            vo.setHasData(false);
            return vo;
        }
        PeriodAggregate aggregate = aggregate(loadDaily(storeId, base.start, base.end), true);
        vo.setInflowTotal(aggregate.inflowTotal);
        vo.setAlarmTotal(aggregate.alarmTotal);
        vo.setHasData(aggregate.inflowTotal != null || aggregate.alarmTotal != null);
        return vo;
    }

    private void fillCompareDelta(ReportCompareVO compare, Integer inflow, Integer alarmTotal) {
        if (compare == null) {
            return;
        }
        if (compare.getInflowTotal() != null && inflow != null) {
            int diff = inflow - compare.getInflowTotal();
            compare.setInflowDiff(diff);
            if (compare.getInflowTotal() > 0) {
                compare.setInflowPct(round1(diff * 100.0 / compare.getInflowTotal()));
            }
        }
        if (compare.getAlarmTotal() != null && alarmTotal != null) {
            compare.setAlarmDiff(alarmTotal - compare.getAlarmTotal());
        }
    }

    // ------------------------------------------------------------------
    // 序列
    // ------------------------------------------------------------------

    private List<ReportDailyPointVO> buildDailySeries(List<DailyData> days, Set<LocalDate> holidayDates) {
        List<ReportDailyPointVO> series = new ArrayList<>();
        for (DailyData day : days) {
            ReportDailyPointVO point = new ReportDailyPointVO();
            point.setDate(day.getDate());
            point.setWeekday(weekday(day.getDate()));
            point.setIsHoliday(holidayDates.contains(day.getDate()));
            if (day.hasTraffic()) {
                point.setInflowTotal(day.getTraffic().getInflowTotal());
                point.setOutflowTotal(day.getTraffic().getOutflowTotal());
                point.setNetFlow(net(day.getTraffic().getInflowTotal(), day.getTraffic().getOutflowTotal()));
                point.setPeakVal(day.getTraffic().getPeakVal());
                point.setPeakHour(day.getTraffic().getPeakHour());
            }
            if (day.hasAlarm()) {
                point.setQueueAlarmCount(day.getAlarm().getQueueAlarmCount());
                point.setAreaAlarmCount(day.getAlarm().getAreaAlarmCount());
                point.setAlarmTotal(day.getAlarm().getAlarmTotal());
            }
            point.setFlowScore(day.getFlowScore());
            point.setAlarmHealthScore(day.getAlarmHealthScore());
            point.setTotalScore(day.getTotalScore());
            point.setHasData(day.hasTraffic() || day.hasAlarm());
            series.add(point);
        }
        return series;
    }

    private List<ReportMonthlyPointVO> buildMonthlySeries(List<DailyData> days, int year) {
        List<ReportMonthlyPointVO> series = new ArrayList<>();
        for (int month = 1; month <= 12; month++) {
            ReportMonthlyPointVO point = new ReportMonthlyPointVO();
            point.setMonth(month);
            Integer inflow = null;
            Integer outflow = null;
            Integer peak = null;
            Integer alarm = null;
            int dataDays = 0;
            long scoreSum = 0;
            int scoreCount = 0;
            for (DailyData day : days) {
                if (day.getDate().getYear() != year || day.getDate().getMonthValue() != month) {
                    continue;
                }
                if (day.hasTraffic()) {
                    dataDays++;
                    inflow = add(inflow, day.getTraffic().getInflowTotal());
                    outflow = add(outflow, day.getTraffic().getOutflowTotal());
                    if (day.getTraffic().getPeakVal() != null
                            && (peak == null || day.getTraffic().getPeakVal() > peak)) {
                        peak = day.getTraffic().getPeakVal();
                    }
                }
                if (day.hasAlarm()) {
                    alarm = add(alarm, day.getAlarm().getAlarmTotal());
                }
                if (day.getTotalScore() != null) {
                    scoreSum += day.getTotalScore();
                    scoreCount++;
                }
            }
            point.setInflowTotal(inflow);
            point.setOutflowTotal(outflow);
            point.setPeakVal(peak);
            point.setAlarmTotal(alarm);
            point.setDataDays(dataDays);
            point.setTotalScore(scoreCount == 0 ? null : (int) Math.round((double) scoreSum / scoreCount));
            point.setHasData(dataDays > 0 || alarm != null);
            series.add(point);
        }
        return series;
    }

    private List<ReportQuarterVO> buildQuarterCompare(List<DailyData> days) {
        List<ReportQuarterVO> quarters = new ArrayList<>();
        for (int quarter = 1; quarter <= 4; quarter++) {
            ReportQuarterVO vo = new ReportQuarterVO();
            vo.setQuarter("Q" + quarter);
            Integer inflow = null;
            Integer outflow = null;
            int dataDays = 0;
            long scoreSum = 0;
            int scoreCount = 0;
            int startMonth = (quarter - 1) * 3 + 1;
            for (DailyData day : days) {
                int month = day.getDate().getMonthValue();
                if (month < startMonth || month > startMonth + 2) {
                    continue;
                }
                if (day.hasTraffic()) {
                    dataDays++;
                    inflow = add(inflow, day.getTraffic().getInflowTotal());
                    outflow = add(outflow, day.getTraffic().getOutflowTotal());
                }
                if (day.getTotalScore() != null) {
                    scoreSum += day.getTotalScore();
                    scoreCount++;
                }
            }
            vo.setInflowTotal(inflow);
            vo.setOutflowTotal(outflow);
            vo.setDataDays(dataDays);
            vo.setTotalScore(scoreCount == 0 ? null : (int) Math.round((double) scoreSum / scoreCount));
            vo.setHasData(dataDays > 0);
            quarters.add(vo);
        }
        return quarters;
    }

    private ReportWorkdayWeekendVO buildWorkdayWeekend(List<DailyData> days) {
        ReportWorkdayWeekendVO vo = new ReportWorkdayWeekendVO();
        long workdaySum = 0;
        int workdayDays = 0;
        long weekendSum = 0;
        int weekendDays = 0;
        for (DailyData day : days) {
            if (!day.hasTraffic() || day.getTraffic().getInflowTotal() == null) {
                continue;
            }
            DayOfWeek weekday = day.getDate().getDayOfWeek();
            if (weekday == DayOfWeek.SATURDAY || weekday == DayOfWeek.SUNDAY) {
                weekendSum += day.getTraffic().getInflowTotal();
                weekendDays++;
            } else {
                workdaySum += day.getTraffic().getInflowTotal();
                workdayDays++;
            }
        }
        if (workdayDays > 0) {
            vo.setWorkdayDailyAvg((int) Math.round((double) workdaySum / workdayDays));
        }
        if (weekendDays > 0) {
            vo.setWeekendDailyAvg((int) Math.round((double) weekendSum / weekendDays));
        }
        if (vo.getWorkdayDailyAvg() != null && vo.getWeekendDailyAvg() != null) {
            vo.setDiff(vo.getWeekendDailyAvg() - vo.getWorkdayDailyAvg());
            if (vo.getWorkdayDailyAvg() > 0) {
                vo.setPct(round1(vo.getDiff() * 100.0 / vo.getWorkdayDailyAvg()));
            }
            vo.setHasData(true);
        } else {
            vo.setHasData(false);
        }
        return vo;
    }

    private ReportSegmentRhythmVO buildSegmentRhythm(List<DailyData> days, LocalDate monthStart) {
        ReportSegmentRhythmVO vo = new ReportSegmentRhythmVO();
        int lastDay = monthStart.lengthOfMonth();
        long firstSum = 0;
        int firstDays = 0;
        long lastSum = 0;
        int lastDays = 0;
        for (DailyData day : days) {
            if (!day.hasTraffic() || day.getTraffic().getInflowTotal() == null) {
                continue;
            }
            int dayOfMonth = day.getDate().getDayOfMonth();
            if (dayOfMonth <= 10) {
                firstSum += day.getTraffic().getInflowTotal();
                firstDays++;
            } else if (dayOfMonth >= 21) {
                lastSum += day.getTraffic().getInflowTotal();
                lastDays++;
            }
        }
        if (firstDays > 0) {
            vo.setFirstDecadeDailyAvg((int) Math.round((double) firstSum / firstDays));
        }
        if (lastDays > 0) {
            vo.setLastDecadeDailyAvg((int) Math.round((double) lastSum / lastDays));
        }
        if (vo.getFirstDecadeDailyAvg() != null && vo.getLastDecadeDailyAvg() != null) {
            int diff = vo.getLastDecadeDailyAvg() - vo.getFirstDecadeDailyAvg();
            vo.setPct(vo.getFirstDecadeDailyAvg() > 0
                    ? round1(diff * 100.0 / vo.getFirstDecadeDailyAvg()) : null);
            vo.setDirection(diff >= 0 ? "后段走强" : "前段更强");
            vo.setHasData(true);
        } else {
            vo.setHasData(false);
        }
        return vo;
    }

    private List<Integer> averageHourly(List<DailyData> days, boolean inflow) {
        long[] sums = new long[HOURS_PER_DAY];
        int[] counts = new int[HOURS_PER_DAY];
        for (DailyData day : days) {
            if (!day.hasTraffic()) {
                continue;
            }
            List<Integer> hourly = hourly(day.getTraffic(), inflow);
            for (int hour = 0; hour < HOURS_PER_DAY && hour < hourly.size(); hour++) {
                Integer value = hourly.get(hour);
                if (value != null) {
                    sums[hour] += value;
                    counts[hour]++;
                }
            }
        }
        List<Integer> result = new ArrayList<>();
        for (int hour = 0; hour < HOURS_PER_DAY; hour++) {
            result.add(counts[hour] == 0 ? null : (int) Math.round((double) sums[hour] / counts[hour]));
        }
        return result;
    }

    private List<Integer> hourly(ReportTrafficDailyVO traffic, boolean inflow) {
        if (traffic == null) {
            return emptyHourly();
        }
        List<Integer> source = inflow ? traffic.getHourlyInflow() : traffic.getHourlyOutflow();
        if (source == null) {
            return emptyHourly();
        }
        List<Integer> result = new ArrayList<>(source);
        while (result.size() < HOURS_PER_DAY) {
            result.add(null);
        }
        if (result.size() > HOURS_PER_DAY) {
            return new ArrayList<>(result.subList(0, HOURS_PER_DAY));
        }
        return result;
    }

    private List<ReportRealtimeDynamicVO> realtimeDynamics(ReportTrafficDailyVO traffic) {
        List<ReportRealtimeDynamicVO> dynamics = new ArrayList<>();
        if (traffic == null) {
            return dynamics;
        }
        List<Integer> inflow = hourly(traffic, true);
        List<Integer> outflow = hourly(traffic, false);
        for (int hour = HOURS_PER_DAY - 1; hour >= 0 && dynamics.size() < 3; hour--) {
            Integer in = inflow.get(hour);
            Integer out = outflow.get(hour);
            if (in == null && out == null) {
                continue;
            }
            ReportRealtimeDynamicVO dynamic = new ReportRealtimeDynamicVO();
            dynamic.setTime(formatHour(hour));
            dynamic.setInflow(in);
            dynamic.setOutflow(out);
            dynamic.setNetFlow(net(in, out));
            dynamics.add(0, dynamic);
        }
        return dynamics;
    }

    private Integer lastHourInflow(ReportTrafficDailyVO traffic) {
        if (traffic == null) {
            return null;
        }
        List<Integer> inflow = hourly(traffic, true);
        for (int hour = HOURS_PER_DAY - 1; hour >= 0; hour--) {
            if (inflow.get(hour) != null) {
                return inflow.get(hour);
            }
        }
        return null;
    }

    // ------------------------------------------------------------------
    // 节假日
    // ------------------------------------------------------------------

    private List<ReportHolidayFestivalVO> buildFestivals(List<ReportHolidayConfigEntity> configs,
                                                         int year,
                                                         List<DailyData> currentYear,
                                                         List<DailyData> previousYear,
                                                         LocalDate today) {
        List<ReportHolidayFestivalVO> festivals = new ArrayList<>();
        List<ReportHolidayConfigEntity> previousConfigs = reportHolidayService.listByYear(year - 1);
        Map<LocalDate, DailyData> currentMap = byDate(currentYear);
        Map<LocalDate, DailyData> previousMap = byDate(previousYear);

        for (ReportHolidayConfigEntity config : configs) {
            if (Integer.valueOf(1).equals(config.getIsAdjustWorkday())) {
                continue;
            }
            ReportHolidayFestivalVO festival = new ReportHolidayFestivalVO();
            festival.setName(config.getName());
            festival.setStartDate(config.getStartDate());
            festival.setEndDate(config.getEndDate());
            festival.setDays((int) ChronoUnit.DAYS.between(config.getStartDate(), config.getEndDate()) + 1);

            GroupStats stats = collect(config.getStartDate(), config.getEndDate(), today, currentMap);
            festival.setInflowTotal(stats.inflowDays == 0 ? null : (int) stats.inflowSum);
            festival.setDailyAvgInflow(stats.dailyAvgInflow());
            festival.setAlarmTotal(stats.alarmDays == 0 ? null : (int) stats.alarmSum);
            festival.setHasData(stats.inflowDays > 0 || stats.alarmDays > 0);

            ReportHolidayConfigEntity previous = findConfig(previousConfigs, config.getName());
            if (previous != null) {
                GroupStats previousStats = collect(previous.getStartDate(), previous.getEndDate(),
                        today, previousMap);
                festival.setYoyPct(diffRate(stats.dailyAvgInflow(), previousStats.dailyAvgInflow()));
            }
            festivals.add(festival);
        }
        return festivals;
    }

    private Double buildHolidayYoY(int year, List<DailyData> all, LocalDate today) {
        List<ReportHolidayConfigEntity> previousConfigs = reportHolidayService.listByYear(year - 1);
        if (previousConfigs.isEmpty()) {
            return null;
        }
        Set<LocalDate> previousHolidays = expandHolidayDates(previousConfigs);
        List<DailyData> previousYear = filterYear(all, year - 1, today);
        GroupStats previousStats = new GroupStats();
        for (DailyData day : previousYear) {
            if (previousHolidays.contains(day.getDate())) {
                previousStats.add(day);
            }
        }
        List<ReportHolidayConfigEntity> configs = reportHolidayService.listByYear(year);
        Set<LocalDate> currentHolidays = expandHolidayDates(configs);
        GroupStats currentStats = new GroupStats();
        for (DailyData day : filterYear(all, year, today)) {
            if (currentHolidays.contains(day.getDate())) {
                currentStats.add(day);
            }
        }
        return diffRate(currentStats.dailyAvgInflow(), previousStats.dailyAvgInflow());
    }

    private GroupStats collect(LocalDate start, LocalDate end, LocalDate today,
                               Map<LocalDate, DailyData> map) {
        GroupStats stats = new GroupStats();
        for (LocalDate date = start; !date.isAfter(end) && !date.isAfter(today); date = date.plusDays(1)) {
            DailyData day = map.get(date);
            if (day == null) {
                day = new DailyData();
                day.setDate(date);
            }
            stats.add(day);
        }
        return stats;
    }

    private ReportHolidayConfigEntity findConfig(List<ReportHolidayConfigEntity> configs, String name) {
        for (ReportHolidayConfigEntity config : configs) {
            if (!Integer.valueOf(1).equals(config.getIsAdjustWorkday()) && name.equals(config.getName())) {
                return config;
            }
        }
        return null;
    }

    private Set<LocalDate> holidayDatesForRange(LocalDate start, LocalDate end) {
        Set<LocalDate> dates = new HashSet<>();
        for (int year = start.getYear(); year <= end.getYear(); year++) {
            dates.addAll(expandHolidayDates(reportHolidayService.listByYear(year)));
        }
        return dates;
    }

    private Set<LocalDate> expandHolidayDates(List<ReportHolidayConfigEntity> configs) {
        Set<LocalDate> dates = new HashSet<>();
        for (ReportHolidayConfigEntity config : configs) {
            if (Integer.valueOf(1).equals(config.getIsAdjustWorkday())) {
                continue;
            }
            LocalDate date = config.getStartDate();
            while (date != null && config.getEndDate() != null && !date.isAfter(config.getEndDate())) {
                dates.add(date);
                date = date.plusDays(1);
            }
        }
        return dates;
    }

    private Set<LocalDate> expandAdjustWorkdays(List<ReportHolidayConfigEntity> configs) {
        Set<LocalDate> dates = new HashSet<>();
        for (ReportHolidayConfigEntity config : configs) {
            if (!Integer.valueOf(1).equals(config.getIsAdjustWorkday())) {
                continue;
            }
            LocalDate date = config.getStartDate();
            while (date != null && config.getEndDate() != null && !date.isAfter(config.getEndDate())) {
                dates.add(date);
                date = date.plusDays(1);
            }
        }
        return dates;
    }

    private boolean isWorkday(LocalDate date, Set<LocalDate> adjustWorkdays) {
        if (adjustWorkdays.contains(date)) {
            return true;
        }
        DayOfWeek weekday = date.getDayOfWeek();
        return weekday != DayOfWeek.SATURDAY && weekday != DayOfWeek.SUNDAY;
    }

    private List<DailyData> filterYear(List<DailyData> days, int year, LocalDate today) {
        List<DailyData> result = new ArrayList<>();
        for (DailyData day : days) {
            if (day.getDate().getYear() == year && !day.getDate().isAfter(today)) {
                result.add(day);
            }
        }
        return result;
    }

    private Map<LocalDate, DailyData> byDate(List<DailyData> days) {
        Map<LocalDate, DailyData> map = new HashMap<>();
        for (DailyData day : days) {
            map.put(day.getDate(), day);
        }
        return map;
    }

    // ------------------------------------------------------------------
    // 店铺对比
    // ------------------------------------------------------------------

    private ReportStoreCompareItemVO buildCompareItem(Long storeId, LocalDate start, LocalDate end) {
        ReportStoreCompareItemVO item = new ReportStoreCompareItemVO();
        item.setStoreId(storeId);
        item.setStoreName(storeName(storeId));
        PeriodAggregate aggregate = aggregate(loadDaily(storeId, start, end), true);
        item.setInflowTotal(aggregate.inflowTotal);
        item.setOutflowTotal(aggregate.outflowTotal);
        item.setNetFlow(net(aggregate.inflowTotal, aggregate.outflowTotal));
        item.setPeakVal(aggregate.peakVal);
        item.setPeakHour(aggregate.peakHour);
        item.setQueueAlarmCount(aggregate.queueAlarmCount);
        item.setAreaAlarmCount(aggregate.areaAlarmCount);
        item.setAlarmTotal(aggregate.alarmTotal);
        item.setFlowScore(aggregate.flowScore);
        item.setAlarmHealthScore(aggregate.alarmHealthScore);
        item.setTotalScore(aggregate.totalScore);
        item.setScoreGrade(aggregate.scoreGrade);
        item.setHasData(aggregate.dataDays > 0 || aggregate.alarmValidDays > 0);

        LocalDate lastStart = start.minusYears(1);
        LocalDate lastEnd = end.minusYears(1);
        if (!lastEnd.isBefore(MIN_QUERY_DATE)) {
            PeriodAggregate last = aggregate(loadDaily(storeId, lastStart, lastEnd), true);
            item.setYoyInflowTotal(last.inflowTotal);
            if (last.inflowTotal != null && last.inflowTotal > 0 && aggregate.inflowTotal != null) {
                item.setYoyPct(round1((aggregate.inflowTotal - last.inflowTotal) * 100.0 / last.inflowTotal));
            }
        }
        return item;
    }

    private List<ReportCompareRowVO> buildCompareRows(ReportStoreCompareItemVO a, ReportStoreCompareItemVO b) {
        List<ReportCompareRowVO> rows = new ArrayList<>();
        rows.add(row("综合评分", "分", a.getTotalScore(), b.getTotalScore(), "high"));
        rows.add(row("客流规模分", "分", a.getFlowScore(), b.getFlowScore(), "high"));
        rows.add(row("告警健康分", "分", a.getAlarmHealthScore(), b.getAlarmHealthScore(), "high"));
        rows.add(row("进入人次", "人次", a.getInflowTotal(), b.getInflowTotal(), "high"));
        rows.add(row("净客流", "人次", a.getNetFlow(), b.getNetFlow(), "high"));
        rows.add(row("单小时峰值", "人次/时", a.getPeakVal(), b.getPeakVal(), "high"));
        rows.add(row("告警总数", "条", a.getAlarmTotal(), b.getAlarmTotal(), "low"));
        return rows;
    }

    private ReportCompareRowVO row(String name, String unit, Integer a, Integer b, String better) {
        ReportCompareRowVO row = new ReportCompareRowVO();
        row.setName(name);
        row.setUnit(unit);
        row.setAValue(a);
        row.setBValue(b);
        row.setBetter(better);
        return row;
    }

    // ------------------------------------------------------------------
    // 工具
    // ------------------------------------------------------------------

    private DateRange resolveRange(String period, LocalDate anchor) {
        DateRange range = new DateRange();
        if ("day".equals(period)) {
            range.start = anchor;
            range.end = anchor;
        } else if ("week".equals(period)) {
            range.start = anchor.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            range.end = range.start.plusDays(6);
        } else if ("month".equals(period)) {
            range.start = anchor.withDayOfMonth(1);
            range.end = range.start.withDayOfMonth(range.start.lengthOfMonth());
        } else if ("year".equals(period)) {
            range.start = LocalDate.of(anchor.getYear(), 1, 1);
            range.end = LocalDate.of(anchor.getYear(), 12, 31);
        } else {
            throw new ServiceException("报表周期仅支持 day/week/month/year");
        }
        return range;
    }

    private DailyData findDay(List<DailyData> days, LocalDate date) {
        for (DailyData day : days) {
            if (day.getDate().equals(date)) {
                return day;
            }
        }
        return null;
    }

    private ReportOverviewVO emptyOverview(ReportOverviewVO vo, String reason) {
        vo.setHasData(false);
        vo.setEmptyReason(reason);
        vo.setAnalysis(new ArrayList<>());
        return vo;
    }

    private ReportPeriodVO emptyPeriod(ReportPeriodVO vo, String reason) {
        vo.setHasData(false);
        vo.setEmptyReason(reason);
        vo.setHourlyInflow(emptyHourly());
        vo.setHourlyOutflow(emptyHourly());
        vo.setAnalysis(new ArrayList<>());
        return vo;
    }

    private ReportHolidayVO emptyHoliday(ReportHolidayVO vo, String reason) {
        vo.setHasData(false);
        vo.setEmptyReason(reason);
        vo.setHolidayHourlyInflow(emptyHourly());
        vo.setWorkdayHourlyInflow(emptyHourly());
        vo.setAnalysis(new ArrayList<>());
        return vo;
    }

    private String storeName(Long storeId) {
        StoreEntity store = storeService.getById(storeId);
        return store == null ? null : store.getName();
    }

    private static String weekday(LocalDate date) {
        return WEEKDAY_NAMES[date.getDayOfWeek().getValue() - 1];
    }

    private static String formatHour(int hour) {
        return String.format(Locale.ROOT, "%02d:00", hour);
    }

    private static List<Integer> emptyHourly() {
        return Collections.nCopies(HOURS_PER_DAY, (Integer) null);
    }

    private static Integer add(Integer left, Integer right) {
        if (right == null) {
            return left;
        }
        return left == null ? right : left + right;
    }

    private static Integer net(Integer inflow, Integer outflow) {
        if (inflow == null || outflow == null) {
            return null;
        }
        return inflow - outflow;
    }

    private static double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private static Double diffRate(Integer current, Integer base) {
        if (current == null || base == null || base <= 0) {
            return null;
        }
        return round1((current - base) * 100.0 / base);
    }

    /**
     * 内部日数据：客流、告警、参考值与评分一并挂载，避免多次重复查询。
     */
    private static class DailyData {
        private LocalDate date;
        private ReportTrafficDailyVO traffic;
        private ReportStoreAlarmDailyVO alarm;
        private ReportScoreCalculator.Reference reference;
        private Integer flowScore;
        private Integer alarmHealthScore;
        private Integer totalScore;
        private String scoreGrade;
        private String scoreGradeLevel;
        private String alarmGrade;
        private String alarmGradeLevel;

        private boolean hasTraffic() {
            return traffic != null && Boolean.TRUE.equals(traffic.getHasData());
        }

        private boolean hasAlarm() {
            return alarm != null && Boolean.TRUE.equals(alarm.getHasData());
        }

        private LocalDate getDate() {
            return date;
        }

        private void setDate(LocalDate date) {
            this.date = date;
        }

        private ReportTrafficDailyVO getTraffic() {
            return traffic;
        }

        private void setTraffic(ReportTrafficDailyVO traffic) {
            this.traffic = traffic;
        }

        private ReportStoreAlarmDailyVO getAlarm() {
            return alarm;
        }

        private void setAlarm(ReportStoreAlarmDailyVO alarm) {
            this.alarm = alarm;
        }

        private ReportScoreCalculator.Reference getReference() {
            return reference;
        }

        private void setReference(ReportScoreCalculator.Reference reference) {
            this.reference = reference;
        }

        private Integer getFlowScore() {
            return flowScore;
        }

        private void setFlowScore(Integer flowScore) {
            this.flowScore = flowScore;
        }

        private Integer getAlarmHealthScore() {
            return alarmHealthScore;
        }

        private void setAlarmHealthScore(Integer alarmHealthScore) {
            this.alarmHealthScore = alarmHealthScore;
        }

        private Integer getTotalScore() {
            return totalScore;
        }

        private void setTotalScore(Integer totalScore) {
            this.totalScore = totalScore;
        }

        private String getScoreGrade() {
            return scoreGrade;
        }

        private void setScoreGrade(String scoreGrade) {
            this.scoreGrade = scoreGrade;
        }

        private String getScoreGradeLevel() {
            return scoreGradeLevel;
        }

        private void setScoreGradeLevel(String scoreGradeLevel) {
            this.scoreGradeLevel = scoreGradeLevel;
        }

        private String getAlarmGrade() {
            return alarmGrade;
        }

        private void setAlarmGrade(String alarmGrade) {
            this.alarmGrade = alarmGrade;
        }

        private String getAlarmGradeLevel() {
            return alarmGradeLevel;
        }

        private void setAlarmGradeLevel(String alarmGradeLevel) {
            this.alarmGradeLevel = alarmGradeLevel;
        }
    }

    private static class PeriodAggregate {
        private Integer inflowTotal;
        private Integer outflowTotal;
        private Integer peakVal;
        private String peakHour;
        private Integer inflowDailyAvg;
        private int dataDays;
        private Integer queueAlarmCount;
        private Integer areaAlarmCount;
        private Integer alarmTotal;
        private Double alarmPeriodDailyAvg;
        private int alarmValidDays;
        private Integer flowScore;
        private Integer alarmHealthScore;
        private Integer totalScore;
        private String scoreGrade;
        private String scoreGradeLevel;
        private String alarmGrade;
        private String alarmGradeLevel;
    }

    private static class DateRange {
        private LocalDate start;
        private LocalDate end;
    }

    /**
     * 节假日/工作日分组统计。
     */
    private static class GroupStats {
        private int days;
        private int inflowDays;
        private long inflowSum;
        private int alarmDays;
        private long alarmSum;
        private long[] hourlySum = new long[HOURS_PER_DAY];
        private int[] hourlyCount = new int[HOURS_PER_DAY];

        private void add(DailyData day) {
            days++;
            if (day.hasTraffic() && day.getTraffic().getInflowTotal() != null) {
                inflowDays++;
                inflowSum += day.getTraffic().getInflowTotal();
            }
            if (day.hasAlarm() && day.getAlarm().getAlarmTotal() != null) {
                alarmDays++;
                alarmSum += day.getAlarm().getAlarmTotal();
            }
            if (day.hasTraffic() && day.getTraffic().getHourlyInflow() != null) {
                List<Integer> hourly = day.getTraffic().getHourlyInflow();
                for (int hour = 0; hour < HOURS_PER_DAY && hour < hourly.size(); hour++) {
                    Integer value = hourly.get(hour);
                    if (value != null) {
                        hourlySum[hour] += value;
                        hourlyCount[hour]++;
                    }
                }
            }
        }

        private Integer dailyAvgInflow() {
            return inflowDays == 0 ? null : (int) Math.round((double) inflowSum / inflowDays);
        }

        private Double dailyAvgAlarm() {
            return alarmDays == 0 ? null : round1(alarmSum * 1.0 / alarmDays);
        }

        private List<Integer> hourlyAvg() {
            List<Integer> result = new ArrayList<>();
            for (int hour = 0; hour < HOURS_PER_DAY; hour++) {
                result.add(hourlyCount[hour] == 0 ? null
                        : (int) Math.round((double) hourlySum[hour] / hourlyCount[hour]));
            }
            return result;
        }

        private String peakHour() {
            int peakHour = -1;
            long peak = -1;
            for (int hour = 0; hour < HOURS_PER_DAY; hour++) {
                if (hourlyCount[hour] == 0) {
                    continue;
                }
                long avg = Math.round((double) hourlySum[hour] / hourlyCount[hour]);
                if (avg > peak) {
                    peak = avg;
                    peakHour = hour;
                }
            }
            return peakHour < 0 ? null : formatHour(peakHour);
        }

        private Integer peakVal() {
            int peakHourIndex = -1;
            long peak = -1;
            for (int hour = 0; hour < HOURS_PER_DAY; hour++) {
                if (hourlyCount[hour] == 0) {
                    continue;
                }
                long avg = Math.round((double) hourlySum[hour] / hourlyCount[hour]);
                if (avg > peak) {
                    peak = avg;
                    peakHourIndex = hour;
                }
            }
            return peakHourIndex < 0 ? null : (int) peak;
        }
    }
}
