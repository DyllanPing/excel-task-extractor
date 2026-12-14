package com.unicom.video_server.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.unicom.handler.ServiceException;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.video_server.dto.StoreMonthlyPageDTO;
import com.unicom.video_server.mapper.InspectionRecordMapper;
import com.unicom.video_server.utils.SessionRoleUtils;
import com.unicom.video_server.vo.StoreMonthlyVO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.YearMonth;
import java.time.temporal.TemporalAdjusters;

/** 月份参数和数据库DATETIME均按Asia/Shanghai自然月解释，不按JVM默认时区换算。 */
@Service
public class InspectionMonthlyService {
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    @Resource private InspectionAccessService accessService;
    @Resource private InspectionRecordMapper recordMapper;
    @Value("${inspection.monthly-target-count:8}")
    private int targetCount = 8;

    @PostConstruct
    public void validateTarget() {
        if (targetCount <= 0) throw new ServiceException("月巡店目标次数必须大于0");
    }

    public IPage<StoreMonthlyVO> page(StoreMonthlyPageDTO dto) {
        validateTarget();
        if (dto.getMonth() != null && !dto.getMonth().matches("[0-9]{4}-(0[1-9]|1[0-2])")) {
            throw new ServiceException("月份格式应为yyyy-MM");
        }
        if (dto.getPageNum() == null || dto.getPageNum() < 1 || dto.getPageSize() == null
                || dto.getPageSize() < 1 || dto.getPageSize() > 100) {
            throw new ServiceException("页码必须大于0，每页条数须为1至100");
        }
        String dateRange = dto.getDateRange();
        if ((dateRange == null || dateRange.trim().isEmpty()) && dto.getMonth() == null) {
            throw new ServiceException("月份不能为空");
        }
        Long enterpriseId = accessService.requireRole(false, false);
        if (dto.getStoreId() != null) accessService.requireStore(dto.getStoreId());
        LocalDateTime start;
        LocalDateTime end;
        if (dateRange == null || dateRange.trim().isEmpty()) {
            YearMonth month = YearMonth.parse(dto.getMonth());
            start = month.atDay(1).atStartOfDay();
            end = month.plusMonths(1).atDay(1).atStartOfDay();
        } else if ("all".equals(dateRange)) {
            start = null;
            end = null;
        } else if ("month".equals(dateRange) || "week".equals(dateRange) || "today".equals(dateRange)) {
            LocalDate today = LocalDate.now(BUSINESS_ZONE);
            if ("today".equals(dateRange)) {
                start = today.atStartOfDay();
                end = today.plusDays(1).atStartOfDay();
            } else if ("week".equals(dateRange)) {
                start = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).atStartOfDay();
                end = start.toLocalDate().plusDays(7).atStartOfDay();
            } else {
                start = today.withDayOfMonth(1).atStartOfDay();
                end = today.plusMonths(1).withDayOfMonth(1).atStartOfDay();
            }
        } else {
            throw new ServiceException("时间范围仅支持month、week、today、all");
        }
        IPage<StoreMonthlyVO> result = recordMapper.pageStoreMonthly(
                new Page<>(dto.getPageNum(), dto.getPageSize()), enterpriseId,
                SessionRoleUtils.getCurrentRole(), SessionUserUtils.getUser().getId(),
                SessionRoleUtils.getCurrentStoreId(), dto.getStoreId(),
                start, end);
        result.getRecords().forEach(this::calculate);
        return result;
    }

    void calculate(StoreMonthlyVO row) {
        row.setTargetCount(targetCount);
        BigDecimal hundred = BigDecimal.valueOf(100);
        BigDecimal applicableCount = BigDecimal.valueOf(row.getQualifiedCount())
                .add(BigDecimal.valueOf(row.getProblemCount()));
        row.setQualifiedRate(applicableCount.signum() > 0
                ? BigDecimal.valueOf(row.getQualifiedCount()).multiply(hundred)
                    .divide(applicableCount, 16, RoundingMode.HALF_UP)
                : BigDecimal.ZERO);
        BigDecimal score = row.getTotalScoreSum() > 0
                ? BigDecimal.valueOf(row.getScoreSum()).multiply(hundred)
                    .divide(BigDecimal.valueOf(row.getTotalScoreSum()), 16, RoundingMode.HALF_UP).min(hundred)
                : BigDecimal.ZERO;
        BigDecimal coverage = BigDecimal.valueOf(row.getRecordCount()).multiply(hundred)
                .divide(BigDecimal.valueOf(targetCount), 16, RoundingMode.HALF_UP).min(hundred);
        row.setScoreRate(score);
        row.setCoverageRate(coverage);
        // 分项比例可能为循环小数，综合分合并分母后只做一次四舍五入。
        BigDecimal scoreDenominator = BigDecimal.valueOf(Math.max(1, row.getTotalScoreSum()));
        BigDecimal scoreNumerator = row.getTotalScoreSum() > 0
                ? BigDecimal.valueOf(row.getScoreSum()).multiply(hundred).min(scoreDenominator.multiply(hundred))
                : BigDecimal.ZERO;
        BigDecimal target = BigDecimal.valueOf(targetCount);
        BigDecimal coverageNumerator = BigDecimal.valueOf(row.getRecordCount()).min(target).multiply(hundred);
        row.setCompositeScore(scoreNumerator.multiply(target).multiply(BigDecimal.valueOf(7))
                .add(coverageNumerator.multiply(scoreDenominator).multiply(BigDecimal.valueOf(3)))
                .divide(scoreDenominator.multiply(target).multiply(BigDecimal.TEN), 0, RoundingMode.HALF_UP).intValue());
    }
}
