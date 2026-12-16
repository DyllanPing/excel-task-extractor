package com.unicom.video_server.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.unicom.handler.ServiceException;
import com.unicom.role_right_shiro.mapper.UserMapper;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.video_server.entity.WorkOrderEntity;
import com.unicom.video_server.entity.WorkOrderOperationLogEntity;
import com.unicom.video_server.mapper.StoreMapper;
import com.unicom.video_server.mapper.WorkOrderMapper;
import com.unicom.video_server.mapper.WorkOrderOperationLogMapper;
import com.unicom.video_server.service.impl.WorkOrderServiceImpl;
import com.unicom.video_server.utils.SessionRoleUtils;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import java.util.Arrays;
import java.util.Collections;
import java.util.Map;

import static com.unicom.video_server.service.InspectionTestSupport.inject;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class WorkOrderBannerTest {
    private final WorkOrderServiceImpl service = new WorkOrderServiceImpl();
    private final WorkOrderMapper orders = mock(WorkOrderMapper.class);
    private final WorkOrderOperationLogMapper logs = mock(WorkOrderOperationLogMapper.class);
    private final InspectionAccessService access = mock(InspectionAccessService.class);
    private MockedStatic<SessionRoleUtils> context;
    private MockedStatic<SessionUserUtils> session;
    private WorkOrderEntity order;

    @BeforeEach void setup() {
        inject(service, "workOrderMapper", orders); inject(service, "operationLogMapper", logs);
        inject(service, "accessService", access); inject(service, "storeMapper", mock(StoreMapper.class));
        inject(service, "userMapper", mock(UserMapper.class));
        context = mockStatic(SessionRoleUtils.class); session = mockStatic(SessionUserUtils.class);
        context.when(SessionRoleUtils::getCurrentEnterpriseId).thenReturn(10L);
        context.when(SessionRoleUtils::getCurrentStoreId).thenReturn(20L);
        useRole("admin");
        UserInfo user = new UserInfo(); user.setId(7L);
        session.when(SessionUserUtils::getUser).thenReturn(user);
        when(access.requireRole(false, false)).thenReturn(10L);
        order = new WorkOrderEntity(); order.setId(50L); order.setEnterpriseId(10L);
        order.setStoreId(20L); order.setCreatorId(7L); order.setAssigneeId(7L); order.setStatus("assigned");
        when(orders.selectById(50L)).thenReturn(order);
        when(logs.selectList(any())).thenReturn(Collections.emptyList());
    }

    @AfterEach void close() { session.close(); context.close(); }

    private void useRole(String role) { context.when(SessionRoleUtils::getCurrentRole).thenReturn(role); }

    @ParameterizedTest @ValueSource(strings = {"admin", "inspector", "store_manager"})
    void pendingCountUsesRoleStatusesAndWholeVisibleScope(String role) {
        useRole(role); when(orders.selectCount(any())).thenReturn(12);
        assertEquals(12, service.pendingCount());
        ArgumentCaptor<LambdaQueryWrapper<WorkOrderEntity>> captured = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(orders).selectCount(captured.capture());
        LambdaQueryWrapper<WorkOrderEntity> query = captured.getValue();
        assertScope(query, role);
        assertEquals("id", query.getSqlSelect());
        Map<String, Object> values = query.getParamNameValuePairs();
        assertTrue(values.containsValue("store_manager".equals(role) ? "assigned" : "pending_assign"));
        assertTrue(values.containsValue("store_manager".equals(role) ? "rejected" : "audit"));
        assertFalse(values.containsValue("processing")); assertFalse(values.containsValue("closed"));
        assertFalse(query.getSqlSegment().contains("LIMIT"));
        verify(orders, never()).selectPage(any(), any());
    }

    @Test void noPendingOrdersReturnsZero() {
        when(orders.selectCount(any())).thenReturn(0);
        assertEquals(0, service.pendingCount());
    }

    @ParameterizedTest @ValueSource(strings = {"admin", "inspector", "store_manager"})
    void pageSharesPendingCountVisibility(String role) {
        useRole(role);
        when(orders.selectPage(any(Page.class), any())).thenReturn(new Page<WorkOrderEntity>(1, 10));
        service.page(1, 10, "processing", 10L, null, null);
        ArgumentCaptor<LambdaQueryWrapper<WorkOrderEntity>> captured = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(orders).selectPage(any(Page.class), captured.capture());
        assertScope(captured.getValue(), role);
        assertTrue(captured.getValue().getParamNameValuePairs().containsValue("processing"));
    }

    private void assertScope(LambdaQueryWrapper<WorkOrderEntity> query, String role) {
        String sql = query.getSqlSegment();
        assertTrue(sql.contains("enterprise_id"));
        assertTrue(query.getParamNameValuePairs().containsValue(10L));
        assertEquals("inspector".equals(role), sql.contains("creator_id"));
        assertEquals("store_manager".equals(role), sql.contains("assignee_id"));
        assertEquals("store_manager".equals(role), sql.contains("store_id"));
        if (!"admin".equals(role)) assertTrue(query.getParamNameValuePairs().containsValue(7L));
        if ("store_manager".equals(role)) assertTrue(query.getParamNameValuePairs().containsValue(20L));
    }

    @ParameterizedTest @CsvSource({
            "admin,pending_assign,该工单尚未指派，请选择责任人",
            "admin,assigned,工单已指派，等待责任人开始处理",
            "admin,processing,责任人正在整改，请关注处理进度",
            "admin,audit,整改已提交，请及时验收",
            "admin,rejected,工单已退回，等待责任人重新整改",
            "admin,closed,工单已验收通过，流程已结束",
            "inspector,pending_assign,该工单尚未指派，请选择责任人",
            "inspector,assigned,工单已指派，等待责任人开始处理",
            "inspector,processing,责任人正在整改，请关注处理进度",
            "inspector,audit,整改已提交，请及时验收",
            "inspector,rejected,工单已退回，等待责任人重新整改",
            "inspector,closed,工单已验收通过，流程已结束",
            "store_manager,assigned,你有新指派的工单，请及时开始处理",
            "store_manager,processing,请完成整改并提交验收",
            "store_manager,audit,整改已提交，等待验收",
            "store_manager,rejected,整改未通过验收，请查看退回原因并重新处理",
            "store_manager,closed,工单已验收通过，流程已结束"
    })
    void detailMessageMatchesCurrentRoleAndStatus(String role, String status, String message) {
        useRole(role); order.setStatus(status);
        assertEquals(message, service.detail(50L).getBannerMessage());
    }

    @ParameterizedTest @CsvSource({
            "assigned,该工单已改派给你，请及时开始处理",
            "processing,该工单已改派给你，请继续整改并提交验收",
            "rejected,整改未通过验收，请查看退回原因并重新处理",
            "closed,工单已验收通过，流程已结束"
    })
    void currentReassignmentRespectsLatestStatus(String status, String message) {
        useRole("store_manager"); order.setStatus(status);
        WorkOrderOperationLogEntity changed = reassignment(7L);
        when(logs.selectList(any())).thenReturn(Collections.singletonList(changed));
        assertEquals(message, service.detail(50L).getBannerMessage());
    }

    private WorkOrderOperationLogEntity reassignment(Long targetId) {
        WorkOrderOperationLogEntity log = new WorkOrderOperationLogEntity(); log.setAction("reassign");
        log.setOldAssigneeId(8L); log.setNewAssigneeId(targetId); return log;
    }

    @Test void staleOrOtherAssigneeReassignmentDoesNotShowNewAssignment() {
        useRole("store_manager"); order.setStatus("processing");
        WorkOrderOperationLogEntity started = new WorkOrderOperationLogEntity(); started.setAction("start");
        when(logs.selectList(any())).thenReturn(Arrays.asList(started, reassignment(7L)));
        assertEquals("请完成整改并提交验收", service.detail(50L).getBannerMessage());
        when(logs.selectList(any())).thenReturn(Collections.singletonList(reassignment(9L)));
        assertEquals("请完成整改并提交验收", service.detail(50L).getBannerMessage());
    }

    @ParameterizedTest @ValueSource(strings = {"admin", "inspector", "store_manager"})
    void anotherEnterpriseCannotReadDetail(String role) {
        useRole(role); order.setEnterpriseId(11L);
        assertThrows(ServiceException.class, () -> service.detail(50L));
        verifyNoInteractions(logs);
    }

    @Test void nonCreatorOrOldAssigneeOrOtherStoreCannotReadDetail() {
        useRole("inspector"); order.setCreatorId(8L);
        assertThrows(ServiceException.class, () -> service.detail(50L));
        useRole("store_manager"); order.setAssigneeId(8L);
        assertThrows(ServiceException.class, () -> service.detail(50L));
        order.setAssigneeId(7L); order.setStoreId(21L);
        assertThrows(ServiceException.class, () -> service.detail(50L));
        verifyNoInteractions(logs);
    }

    @Test void invalidIdentityIsRejectedBeforeQueries() {
        when(access.requireRole(false, false)).thenThrow(new ServiceException("巡店身份已失效"));
        assertThrows(ServiceException.class, service::pendingCount);
        assertThrows(ServiceException.class, () -> service.page(1, 10, null, null, null, null));
        assertThrows(ServiceException.class, () -> service.detail(50L));
        verifyNoInteractions(orders, logs);
    }

    @Test void unknownStatusHasNoBannerAndMissingOrderFails() {
        order.setStatus("unknown"); assertNull(service.detail(50L).getBannerMessage());
        when(orders.selectById(50L)).thenReturn(null);
        assertThrows(ServiceException.class, () -> service.detail(50L));
        assertThrows(ServiceException.class, () -> service.detail(null));
    }
}
