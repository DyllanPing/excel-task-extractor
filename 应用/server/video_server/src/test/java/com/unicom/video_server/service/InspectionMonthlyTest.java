package com.unicom.video_server.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.unicom.handler.ServiceException;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.video_server.dto.StoreMonthlyPageDTO;
import com.unicom.video_server.mapper.InspectionRecordMapper;
import com.unicom.video_server.utils.SessionRoleUtils;
import com.unicom.video_server.vo.StoreMonthlyVO;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.DayOfWeek;
import java.time.ZoneId;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class InspectionMonthlyTest {
    @Test void qualifiedRateUsesApplicableItemsAndHandlesEmptyRecords() {
        InspectionMonthlyService service = new InspectionMonthlyService();
        StoreMonthlyVO row = row(5, 674, 704);
        row.setQualifiedCount(125);
        row.setProblemCount(8);
        service.calculate(row);
        assertEquals(8, row.getProblemCount());
        assertEquals(0, new BigDecimal("93.9849624060150376").compareTo(row.getQualifiedRate()));
        assertEquals(94, row.getQualifiedRate().setScale(0, java.math.RoundingMode.HALF_UP).intValue());
        row.setQualifiedCount(0);
        service.calculate(row);
        assertEquals(0, BigDecimal.ZERO.compareTo(row.getQualifiedRate()));
        row.setProblemCount(0);
        service.calculate(row);
        assertEquals(0, BigDecimal.ZERO.compareTo(row.getQualifiedRate()));
        row.setQualifiedCount(10);
        service.calculate(row);
        assertEquals(0, BigDecimal.valueOf(100).compareTo(row.getQualifiedRate()));
    }

    @Test void returnsMonthlyCardTargetAndUnroundedRates() {
        InspectionMonthlyService service = new InspectionMonthlyService();
        StoreMonthlyVO row = row(5, 674, 704);
        service.calculate(row);
        assertEquals(8, row.getTargetCount());
        assertEquals(86, row.getCompositeScore());
        assertEquals(63, row.getCoverageRate().setScale(0, java.math.RoundingMode.HALF_UP).intValue());
        assertEquals(96, row.getScoreRate().setScale(0, java.math.RoundingMode.HALF_UP).intValue());
        InspectionTestSupport.inject(service, "targetCount", 4);
        service.calculate(row);
        assertEquals(4, row.getTargetCount());
    }

    @Test void homeCountsTwoCamerasAsOneInspection() {
        com.unicom.video_server.controller.InspectionRecordController controller = new com.unicom.video_server.controller.InspectionRecordController();
        InspectionRecordMapper mapper = mock(InspectionRecordMapper.class);
        InspectionTestSupport.inject(controller, "recordMapper", mapper);
        com.unicom.video_server.entity.InspectionRecordEntity a = new com.unicom.video_server.entity.InspectionRecordEntity();
        a.setId(1L); a.setSessionId(90L); a.setScore(5); a.setUnqualifiedCount(0);
        com.unicom.video_server.entity.InspectionRecordEntity b = new com.unicom.video_server.entity.InspectionRecordEntity();
        b.setId(2L); b.setSessionId(90L); b.setScore(10); b.setUnqualifiedCount(1);
        com.unicom.video_server.entity.InspectionRecordEntity onsite = new com.unicom.video_server.entity.InspectionRecordEntity();
        onsite.setId(3L); onsite.setSessionId(91L); onsite.setScore(5); onsite.setUnqualifiedCount(0);
        when(mapper.selectList(any())).thenReturn(Arrays.asList(a, b, onsite), Collections.emptyList());
        try (MockedStatic<SessionRoleUtils> roles = mockStatic(SessionRoleUtils.class);
             MockedStatic<SessionUserUtils> users = mockStatic(SessionUserUtils.class)) {
            UserInfo user = new UserInfo(); user.setId(7L); users.when(SessionUserUtils::getUser).thenReturn(user);
            roles.when(SessionRoleUtils::getCurrentEnterpriseId).thenReturn(10L);
            roles.when(SessionRoleUtils::getCurrentRole).thenReturn("admin");
            assertEquals(2, controller.homeStats().getData().getTodayCount());
        }
    }

    @Test void scoresWithoutRoundingComponentsAndCapsCoverage() {
        InspectionMonthlyService service = new InspectionMonthlyService();
        StoreMonthlyVO row = row(4, 320, 400);
        service.calculate(row);
        assertEquals(71, row.getCompositeScore());
        assertEquals(0, new BigDecimal("80").compareTo(row.getScoreRate()));
        assertEquals(0, new BigDecimal("50").compareTo(row.getCoverageRate()));
        row = row(9, 0, 0); service.calculate(row);
        assertEquals(30, row.getCompositeScore());
        assertEquals(0, BigDecimal.valueOf(100).compareTo(row.getCoverageRate()));
        row = row(0, 0, 0); service.calculate(row); assertEquals(0, row.getCompositeScore());
        row = row(8, 200, 100); service.calculate(row); assertEquals(100, row.getCompositeScore());
        row = row(4, 1129999999999999999L, 1400000000000000000L);
        service.calculate(row); assertEquals(71, row.getCompositeScore());
        InspectionTestSupport.inject(service, "targetCount", 4);
        row = row(4, 320, 400); service.calculate(row); assertEquals(86, row.getCompositeScore());
        InspectionTestSupport.inject(service, "targetCount", 0);
        assertThrows(ServiceException.class, service::validateTarget);
    }

    @Test void historyFiltersCameraWithoutLosingSnapshot() {
        com.unicom.video_server.controller.InspectionRecordController controller = new com.unicom.video_server.controller.InspectionRecordController();
        InspectionRecordMapper mapper = mock(InspectionRecordMapper.class);
        InspectionAccessService access = mock(InspectionAccessService.class);
        InspectionTestSupport.inject(controller, "recordMapper", mapper);
        InspectionTestSupport.inject(controller, "inspectionAccessService", access);
        InspectionTestSupport.inject(controller, "storeMapper", mock(com.unicom.video_server.mapper.StoreMapper.class));
        InspectionTestSupport.inject(controller, "userMapper", mock(com.unicom.role_right_shiro.mapper.UserMapper.class));
        when(access.requireRole(false, false)).thenReturn(10L);
        com.unicom.video_server.entity.InspectionRecordEntity record = new com.unicom.video_server.entity.InspectionRecordEntity();
        record.setStoreId(20L); record.setEquipmentId(30L); record.setEquipmentName("历史设备名称");
        when(mapper.selectPage(any(), any())).thenAnswer(call -> {
            com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<?> wrapper = call.getArgument(1);
            assertTrue(wrapper.getSqlSegment().contains("equipment_id ="));
            assertTrue(wrapper.getParamNameValuePairs().containsValue("remote"));
            assertTrue(wrapper.getSqlSegment().contains("store_id ="));
            assertTrue(wrapper.getParamNameValuePairs().containsValue(30L));
            return new Page<com.unicom.video_server.entity.InspectionRecordEntity>().setRecords(Collections.singletonList(record));
        });
        try (MockedStatic<SessionRoleUtils> roles = mockStatic(SessionRoleUtils.class);
             MockedStatic<SessionUserUtils> users = mockStatic(SessionUserUtils.class)) {
            UserInfo user = new UserInfo(); user.setId(8L); users.when(SessionUserUtils::getUser).thenReturn(user);
            roles.when(SessionRoleUtils::getCurrentRole).thenReturn("admin");
            com.unicom.video_server.vo.InspectionRecordVO row = controller.page(1, 10, null, 20L, 30L, null).getData().getRecords().get(0);
            assertEquals(30L, row.getEquipmentId()); assertEquals("历史设备名称", row.getEquipmentName());
        }
    }

    @Test void passesShanghaiMonthBoundariesAndTrustedIdentity() {
        InspectionMonthlyService service = new InspectionMonthlyService();
        InspectionAccessService access = mock(InspectionAccessService.class);
        InspectionRecordMapper mapper = mock(InspectionRecordMapper.class);
        InspectionTestSupport.inject(service, "accessService", access);
        InspectionTestSupport.inject(service, "recordMapper", mapper);
        when(access.requireRole(false, false)).thenReturn(10L);
        when(mapper.pageStoreMonthly(any(), anyLong(), anyString(), anyLong(), any(), any(), any(), any()))
                .thenReturn(new Page<StoreMonthlyVO>().setRecords(Collections.singletonList(row(4, 320, 400))));
        try (MockedStatic<SessionRoleUtils> roles = mockStatic(SessionRoleUtils.class);
             MockedStatic<SessionUserUtils> users = mockStatic(SessionUserUtils.class)) {
            UserInfo user = new UserInfo(); user.setId(8L);
            users.when(SessionUserUtils::getUser).thenReturn(user);
            roles.when(SessionRoleUtils::getCurrentRole).thenReturn("inspector");
            roles.when(SessionRoleUtils::getCurrentStoreId).thenReturn(null);
            StoreMonthlyPageDTO dto = new StoreMonthlyPageDTO(); dto.setMonth("2026-10"); dto.setStoreId(20L);
            assertEquals(71, service.page(dto).getRecords().get(0).getCompositeScore());
            verify(access).requireStore(20L);
            verify(mapper).pageStoreMonthly(any(), eq(10L), eq("inspector"), eq(8L), isNull(), eq(20L),
                    eq(LocalDateTime.of(2026, 10, 1, 0, 0)), eq(LocalDateTime.of(2026, 11, 1, 0, 0)));
            when(access.requireStore(20L)).thenThrow(new ServiceException("无权访问该门店"));
            assertThrows(ServiceException.class, () -> service.page(dto));
            verifyNoMoreInteractions(mapper);
        }
    }

    @Test void rejectsBadMonthsAndPaginationBeforeReading() {
        InspectionMonthlyService service = new InspectionMonthlyService();
        for (String month : Arrays.asList(null, "2026-1", "2026-13", "2026-10-01", "bad")) {
            StoreMonthlyPageDTO dto = new StoreMonthlyPageDTO(); dto.setMonth(month);
            assertThrows(ServiceException.class, () -> service.page(dto));
        }
        StoreMonthlyPageDTO dto = new StoreMonthlyPageDTO(); dto.setMonth("2026-10"); dto.setPageSize(101);
        assertThrows(ServiceException.class, () -> service.page(dto));
        dto.setPageSize(10); dto.setPageNum(0);
        assertThrows(ServiceException.class, () -> service.page(dto));
    }

    @Test void supportsCurrentMonthWeekTodayAndAllRanges() {
        InspectionMonthlyService service = new InspectionMonthlyService();
        InspectionAccessService access = mock(InspectionAccessService.class);
        InspectionRecordMapper mapper = mock(InspectionRecordMapper.class);
        InspectionTestSupport.inject(service, "accessService", access);
        InspectionTestSupport.inject(service, "recordMapper", mapper);
        when(access.requireRole(false, false)).thenReturn(10L);
        when(mapper.pageStoreMonthly(any(), anyLong(), anyString(), anyLong(), any(), any(), any(), any()))
                .thenReturn(new Page<StoreMonthlyVO>());
        try (MockedStatic<SessionRoleUtils> roles = mockStatic(SessionRoleUtils.class);
             MockedStatic<SessionUserUtils> users = mockStatic(SessionUserUtils.class)) {
            UserInfo user = new UserInfo(); user.setId(8L); users.when(SessionUserUtils::getUser).thenReturn(user);
            roles.when(SessionRoleUtils::getCurrentRole).thenReturn("admin");
            roles.when(SessionRoleUtils::getCurrentStoreId).thenReturn(null);
            LocalDate today = LocalDate.now(ZoneId.of("Asia/Shanghai"));
            for (String range : Arrays.asList("month", "week", "today", "all")) {
                StoreMonthlyPageDTO dto = new StoreMonthlyPageDTO(); dto.setDateRange(range);
                service.page(dto);
                LocalDateTime expectedStart = null;
                LocalDateTime expectedEnd = null;
                if ("month".equals(range)) {
                    expectedStart = today.withDayOfMonth(1).atStartOfDay();
                    expectedEnd = today.plusMonths(1).withDayOfMonth(1).atStartOfDay();
                } else if ("week".equals(range)) {
                    expectedStart = today.with(java.time.temporal.TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).atStartOfDay();
                    expectedEnd = expectedStart.toLocalDate().plusDays(7).atStartOfDay();
                } else if ("today".equals(range)) {
                    expectedStart = today.atStartOfDay(); expectedEnd = today.plusDays(1).atStartOfDay();
                }
                verify(mapper).pageStoreMonthly(any(), eq(10L), eq("admin"), eq(8L), isNull(), isNull(),
                        eq(expectedStart), eq(expectedEnd));
            }
        }
    }

    @Test void sqlFiltersBeforeAggregationAndUsesExistsForAssignedRecords() throws Exception {
        Configuration config = new Configuration();
        String file = "mapper/InspectionRecordMapper.xml";
        try (InputStream input = getClass().getClassLoader().getResourceAsStream(file)) {
            assertNotNull(input); new XMLMapperBuilder(input, config, file, config.getSqlFragments()).parse();
        }
        for (String role : Arrays.asList("admin", "inspector", "store_manager")) {
            Map<String, Object> params = new HashMap<>(); params.put("role", role); params.put("storeId", 20L);
            params.put("start", LocalDateTime.of(2026, 10, 1, 0, 0));
            params.put("end", LocalDateTime.of(2026, 11, 1, 0, 0));
            String sql = config.getMappedStatement(InspectionRecordMapper.class.getName() + ".pageStoreMonthly")
                    .getBoundSql(params).getSql().replaceAll("\\s+", " ");
            assertTrue(sql.contains("r.create_time >= ? AND r.create_time < ?"));
            assertTrue(sql.contains("r.status = 'completed' AND r.type IN ('remote', 'onsite')"));
            assertTrue(sql.contains("LEFT JOIN")); assertTrue(sql.contains("r.delete_status = 0"));
            assertTrue(sql.contains("COUNT(DISTINCT COALESCE(r.session_id, r.id)) AS record_count"));
            assertTrue(sql.contains("SUM(r.score) AS score_sum, SUM(r.total_score) AS total_score_sum"));
            assertTrue(sql.contains("s.region"));
            assertTrue(sql.contains("m.last_inspection_time"));
            assertTrue(sql.contains("MAX(r.create_time) AS last_inspection_time"));
            assertTrue(sql.contains("SUM(COALESCE(r.qualified_count, 0)) AS qualified_count"));
            assertTrue(sql.contains("SUM(COALESCE(r.unqualified_count, 0) + COALESCE(r.deducted_count, 0)) AS problem_count"));
            assertFalse(sql.contains("r.not_applicable_count"));
            assertEquals(role.equals("inspector"), sql.contains("r.inspector_id = ?"));
            assertEquals(role.equals("store_manager"), sql.contains("AND EXISTS (SELECT 1 FROM work_order"));
            assertEquals(role.equals("store_manager"), sql.contains("AND s.id = ? AND s.id = ?"));
            assertFalse(sql.contains("JOIN work_order"));
        }
        Map<String, Object> allParams = new HashMap<>(); allParams.put("role", "admin"); allParams.put("storeId", 20L);
        String allSql = config.getMappedStatement(InspectionRecordMapper.class.getName() + ".pageStoreMonthly")
                .getBoundSql(allParams).getSql().replaceAll("\\s+", " ");
        assertFalse(allSql.contains("r.create_time >= ? AND r.create_time < ?"));
    }

    private StoreMonthlyVO row(long count, long score, long total) {
        StoreMonthlyVO row = new StoreMonthlyVO(); row.setRecordCount(count); row.setScoreSum(score); row.setTotalScoreSum(total);
        return row;
    }
}
