package com.unicom.video_server.service;

import com.unicom.handler.ServiceException;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.video_server.dto.InspectionCameraItemsDTO;
import com.unicom.video_server.entity.*;
import com.unicom.video_server.mapper.*;
import com.unicom.video_server.vo.*;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import static com.unicom.video_server.service.InspectionTestSupport.inject;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class InspectionCameraTest {
    private final InspectionCameraService service = new InspectionCameraService();
    private final InspectionAccessService access = mock(InspectionAccessService.class);
    private final InspectionTemplateService templates = mock(InspectionTemplateService.class);
    private final InspectionTemplateMapper templateMapper = mock(InspectionTemplateMapper.class);
    private final InspectionCameraItemRelationMapper relations = mock(InspectionCameraItemRelationMapper.class);

    private void setup() {
        inject(service, "access", access);
        inject(service, "templateService", templates);
        inject(service, "templateMapper", templateMapper);
        inject(service, "relationMapper", relations);
        when(access.requireRole(false, false)).thenReturn(10L);
        when(relations.lockCamera(30L)).thenReturn(30L);
        when(templateMapper.lockById(40L)).thenReturn(new InspectionTemplateEntity());
        when(templates.getCurrentTemplate(10L)).thenAnswer(call -> {
            InspectionTemplateVO template = new InspectionTemplateVO(); template.setId(40L);
            InspectionCategoryVO category = new InspectionCategoryVO();
            InspectionItemVO first = new InspectionItemVO(); first.setId(100L); first.setScore(3);
            InspectionItemVO last = new InspectionItemVO(); last.setId(101L); last.setScore(4);
            category.setItems(Arrays.asList(first, last)); template.setCategories(Collections.singletonList(category));
            return template;
        });
    }

    private InspectionCameraItemsDTO dto(List<Long> ids) {
        InspectionCameraItemsDTO dto = new InspectionCameraItemsDTO(); dto.setStoreId(20L); dto.setEquipmentId(30L); dto.setItemIds(ids); return dto;
    }

    @Test void deduplicatesAndClearsButRejectsNullAndForeignItems() {
        setup();
        UserInfo user = new UserInfo(); user.setId(7L);
        try (MockedStatic<SessionUserUtils> session = mockStatic(SessionUserUtils.class)) {
            session.when(SessionUserUtils::getUser).thenReturn(user);
            service.saveItems(dto(Arrays.asList(100L, 100L, 101L)));
            org.mockito.ArgumentCaptor<InspectionCameraItemRelationEntity> captured = org.mockito.ArgumentCaptor.forClass(InspectionCameraItemRelationEntity.class);
            verify(relations, times(2)).insert(captured.capture());
            assertEquals(Arrays.asList(100L, 101L), Arrays.asList(captured.getAllValues().get(0).getItemId(), captured.getAllValues().get(1).getItemId()));
            assertEquals(10L, captured.getValue().getEnterpriseId()); assertEquals(30L, captured.getValue().getEquipmentId());
            clearInvocations(relations);
            service.saveItems(dto(Collections.emptyList())); verify(relations).deleteCameraBatch(30L); verify(relations, never()).insert(any());
            clearInvocations(relations);
            assertThrows(ServiceException.class, () -> service.saveItems(dto(null)));
            assertThrows(ServiceException.class, () -> service.saveItems(dto(Collections.singletonList(999L))));
            assertThrows(ServiceException.class, () -> service.saveItems(dto(Collections.singletonList(null))));
            verify(relations, never()).deleteCameraBatch(anyLong()); verify(relations, never()).insert(any());
        }
    }

    @Test void sharedReadFiltersInactiveItemsAndAllocatesHundredToLinkedItems() {
        setup();
        InspectionCameraItemRelationEntity active = new InspectionCameraItemRelationEntity(); active.setItemId(101L); active.setCreatorId(999L);
        InspectionCameraItemRelationEntity stale = new InspectionCameraItemRelationEntity(); stale.setItemId(888L);
        when(relations.selectList(any())).thenReturn(Arrays.asList(active, stale));
        InspectionTemplateVO template = service.getTemplate(20L, 30L);
        assertEquals(Collections.singletonList("101"), service.getItemIds(20L, 30L));
        assertEquals(100, template.getCategories().get(0).getItems().get(0).getScore());
        assertEquals(100, template.getCategories().get(0).getTotalScore());
        assertEquals(1, template.getCategories().get(0).getItemCount());
        when(relations.selectList(any())).thenReturn(Collections.singletonList(stale));
        InspectionCategoryVO empty = service.getTemplate(20L, 30L).getCategories().get(0);
        assertTrue(empty.getItems().isEmpty()); assertEquals(0, empty.getTotalScore());
    }

    @Test void unlinkedCameraUsesFullTemplateButConfigurationRemainsEmpty() {
        setup();
        when(relations.selectList(any())).thenReturn(Collections.emptyList());
        InspectionCategoryVO category = service.getTemplate(20L, 30L).getCategories().get(0);
        assertEquals(Arrays.asList(100L, 101L), Arrays.asList(
                category.getItems().get(0).getId(), category.getItems().get(1).getId()));
        assertEquals(2, category.getItemCount());
        assertEquals(50, category.getItems().get(0).getScore());
        assertEquals(50, category.getItems().get(1).getScore());
        assertEquals(100, category.getTotalScore());
        assertTrue(service.getItemIds(20L, 30L).isEmpty());
        verify(relations, never()).insert(any());
        when(templates.getCurrentTemplate(10L)).thenReturn(null);
        assertNull(service.getTemplate(20L, 30L));
    }

    @Test void cameraAllocatesAcrossCategoriesWithoutPersistingTemplateScores() {
        setup();
        InspectionTemplateVO enterprise = templates.getCurrentTemplate(10L);
        InspectionCategoryVO second = new InspectionCategoryVO();
        InspectionItemVO third = new InspectionItemVO(); third.setId(102L); third.setScore(9);
        second.setItems(Collections.singletonList(third));
        enterprise.setCategories(Arrays.asList(enterprise.getCategories().get(0), second));
        when(templates.getCurrentTemplate(10L)).thenReturn(enterprise);
        List<InspectionCameraItemRelationEntity> links = new ArrayList<>();
        for (long id : new long[]{100L, 101L, 102L}) {
            InspectionCameraItemRelationEntity link = new InspectionCameraItemRelationEntity(); link.setItemId(id);
            links.add(link);
        }
        when(relations.selectList(any())).thenReturn(links);

        InspectionTemplateVO camera = service.getTemplate(20L, 30L);

        assertEquals(Arrays.asList(33, 33, 34), Arrays.asList(
                camera.getCategories().get(0).getItems().get(0).getScore(),
                camera.getCategories().get(0).getItems().get(1).getScore(),
                camera.getCategories().get(1).getItems().get(0).getScore()));
        assertEquals(66, camera.getCategories().get(0).getTotalScore());
        assertEquals(34, camera.getCategories().get(1).getTotalScore());
        verify(templateMapper, never()).updateById(any());
    }

    @Test void cameraItemIdsAreStringsWithoutPrecisionLossAndEmptyLinksReturnEmptyArray() throws Exception {
        setup();
        long itemId = 9007199254740993L;
        InspectionTemplateVO template = templates.getCurrentTemplate(10L);
        template.getCategories().get(0).getItems().get(0).setId(itemId);
        when(templates.getCurrentTemplate(10L)).thenReturn(template);
        InspectionCameraItemRelationEntity relation = new InspectionCameraItemRelationEntity();
        relation.setItemId(itemId);
        when(relations.selectList(any())).thenReturn(Collections.singletonList(relation));
        com.unicom.video_server.controller.InspectionTemplateController controller =
                new com.unicom.video_server.controller.InspectionTemplateController();
        inject(controller, "cameraService", service);
        com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
        com.fasterxml.jackson.databind.JsonNode data = mapper.readTree(
                mapper.writeValueAsString(controller.getCameraItems(20L, 30L))).get("data");
        assertTrue(data.get(0).isTextual());
        assertEquals("9007199254740993", data.get(0).textValue());
        when(relations.selectList(any())).thenReturn(Collections.emptyList());
        assertEquals("[]", mapper.readTree(mapper.writeValueAsString(
                controller.getCameraItems(20L, 30L))).get("data").toString());
    }

    @Test void permissionFailurePreventsReadAndReplacement() {
        setup();
        when(access.requireCamera(20L, 30L)).thenThrow(new ServiceException("无权访问"));
        assertThrows(ServiceException.class, () -> service.getItemIds(20L, 30L));
        assertThrows(ServiceException.class, () -> service.saveItems(dto(Collections.emptyList())));
        verifyNoInteractions(relations);
    }

    @Test void cameraPageCountsOnlyCurrentTemplateItemsAndPreservesPagination() {
        setup();
        InspectionCameraVO first = new InspectionCameraVO(); first.setEquipmentId(30L);
        InspectionCameraVO second = new InspectionCameraVO(); second.setEquipmentId(31L);
        InspectionCameraVO emptyStore = new InspectionCameraVO(); emptyStore.setStoreId(21L); emptyStore.setStoreName("无摄像头门店");
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<InspectionCameraVO> page =
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(2, 3, 12);
        page.setRecords(Arrays.asList(first, second, emptyStore));
        when(relations.pageCameras(any(), eq(10L), isNull(), isNull(), anyList())).thenReturn(page);
        List<InspectionCameraItemRelationEntity> links = new ArrayList<>();
        for (long itemId : new long[]{100, 101, 888}) {
            InspectionCameraItemRelationEntity link = new InspectionCameraItemRelationEntity();
            link.setEquipmentId(30L); link.setItemId(itemId); links.add(link);
        }
        when(relations.selectList(any())).thenReturn(links);
        com.unicom.video_server.dto.InspectionCameraPageDTO dto = new com.unicom.video_server.dto.InspectionCameraPageDTO();
        dto.setPageNum(2); dto.setPageSize(3);
        try (MockedStatic<com.unicom.video_server.utils.SessionRoleUtils> role =
                     mockStatic(com.unicom.video_server.utils.SessionRoleUtils.class)) {
            role.when(com.unicom.video_server.utils.SessionRoleUtils::getCurrentRole).thenReturn("admin");
            assertSame(page, service.page(dto));
            assertEquals(2, first.getItemCount()); assertEquals(0, second.getItemCount());
            assertNull(emptyStore.getEquipmentId()); assertEquals(0, emptyStore.getItemCount());
            assertEquals(12, page.getTotal()); assertEquals(2, page.getCurrent()); assertEquals(3, page.getSize());
            org.mockito.ArgumentCaptor<com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<InspectionCameraItemRelationEntity>> query =
                    org.mockito.ArgumentCaptor.forClass(com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper.class);
            verify(relations).selectList(query.capture());
            assertTrue(query.getValue().getSqlSegment().contains("enterprise_id ="));
            assertTrue(query.getValue().getSqlSegment().contains("equipment_id IN"));
            assertEquals(new HashSet<>(Arrays.asList(10L, 30L, 31L)),
                    new HashSet<>(query.getValue().getParamNameValuePairs().values()));
            clearInvocations(relations);
            when(templates.getCurrentTemplate(10L)).thenReturn(null);
            service.page(dto);
            assertEquals(0, first.getItemCount()); assertEquals(0, second.getItemCount());
            verify(relations, never()).selectList(any());
            clearInvocations(templates);
            page.setRecords(Collections.singletonList(emptyStore));
            com.unicom.video_server.controller.StoreController controller = new com.unicom.video_server.controller.StoreController();
            inject(controller, "inspectionCameraService", service);
            assertSame(page, controller.pageInspectionCameras(dto).getData());
            assertEquals("无摄像头门店", page.getRecords().get(0).getStoreName());
            assertEquals(0, page.getRecords().get(0).getItemCount());
            verifyNoInteractions(templates);
            verify(relations, never()).selectList(any());
            page.setRecords(Collections.emptyList());
            assertTrue(service.page(dto).getRecords().isEmpty());
            verifyNoInteractions(templates);
        }
    }

    @Test void replacementFailurePropagatesWithinTransaction() {
        setup();
        UserInfo user = new UserInfo(); user.setId(7L);
        try (MockedStatic<SessionUserUtils> session = mockStatic(SessionUserUtils.class)) {
            session.when(SessionUserUtils::getUser).thenReturn(user);
            when(relations.insert(any())).thenThrow(new ServiceException("写入失败"));
            assertThrows(ServiceException.class, () -> service.saveItems(dto(Collections.singletonList(100L))));
            verify(relations).deleteCameraBatch(30L);
        }
    }

    @Test void cameraPageSqlHasTenantStoreDevicePermissionAndStableOrder() throws Exception {
        com.baomidou.mybatisplus.core.MybatisConfiguration configuration = new com.baomidou.mybatisplus.core.MybatisConfiguration();
        try (java.io.InputStream xml = getClass().getClassLoader().getResourceAsStream("mapper/InspectionCameraItemRelationMapper.xml")) {
            assertNotNull(xml);
            new org.apache.ibatis.builder.xml.XMLMapperBuilder(xml, configuration, "mapper/InspectionCameraItemRelationMapper.xml", configuration.getSqlFragments()).parse();
        }
        Map<String, Object> params = new HashMap<>(); params.put("enterpriseId", 10L); params.put("storeId", 20L);
        params.put("userId", 7L); params.put("sharedIds", Arrays.asList("30", "31"));
        String sql = configuration.getMappedStatement("com.unicom.video_server.mapper.InspectionCameraItemRelationMapper.pageCameras")
                .getBoundSql(params).getSql().replaceAll("\\s+", " ");
        assertTrue(sql.contains("s.enterprise_id = ?")); assertTrue(sql.contains("s.id = ?"));
        assertTrue(sql.contains("e.user_id = ?")); assertTrue(sql.contains("OR e.id IN"));
        assertTrue(sql.contains("r.delete_status = 0")); assertTrue(sql.contains("ORDER BY s.id ASC, e.id ASC"));
        assertTrue(sql.contains("LEFT JOIN equipment_camera e"));
        // 设备状态、绑定及设备权限须留在ON中，放回外层WHERE会再次过滤空门店。
        int storeFilter = sql.indexOf("WHERE s.enterprise_id");
        assertTrue(sql.indexOf("e.delete_status = 0") < storeFilter);
        assertTrue(sql.indexOf("e.online NOT IN (2, 3, 4)") < storeFilter);
        assertTrue(sql.indexOf("r.store_id = s.id") < storeFilter);
        assertTrue(sql.indexOf("e.user_id = ?") < storeFilter);
        assertTrue(sql.indexOf("OR e.id IN") < storeFilter);
        assertFalse(sql.contains("SELECT *"));
    }
}
