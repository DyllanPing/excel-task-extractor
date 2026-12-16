package com.unicom.video_server.service;

import com.unicom.handler.ServiceException;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.video_server.dto.*;
import com.unicom.video_server.entity.*;
import com.unicom.video_server.mapper.*;
import com.unicom.video_server.vo.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.*;
import static com.unicom.video_server.service.InspectionTestSupport.inject;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class InspectionSubmissionTest {
    private final InspectionSubmissionService service = new InspectionSubmissionService();
    private final InspectionAccessService access = mock(InspectionAccessService.class);
    private final InspectionCameraService cameras = mock(InspectionCameraService.class);
    private final InspectionCameraItemRelationMapper relations = mock(InspectionCameraItemRelationMapper.class);
    private final InspectionTemplateMapper templates = mock(InspectionTemplateMapper.class);
    private final InspectionTemplateService templateService = mock(InspectionTemplateService.class);
    private final InspectionRecordMapper records = mock(InspectionRecordMapper.class);
    private final InspectionRecordItemMapper items = mock(InspectionRecordItemMapper.class);
    private final InspectionPhotoMapper photos = mock(InspectionPhotoMapper.class);
    private final List<InspectionRecordItemEntity> savedItems = new ArrayList<>();
    private final List<InspectionPhotoEntity> savedPhotos = new ArrayList<>();
    private MockedStatic<SessionUserUtils> session;
    private InspectionRecordSubmitDTO dto;

    @BeforeEach
    void setup() {
        inject(service, "access", access);
        inject(service, "cameraService", cameras);
        inject(service, "cameraRelationMapper", relations);
        inject(service, "templateMapper", templates);
        inject(service, "templateService", templateService);
        inject(service, "recordMapper", records);
        inject(service, "itemMapper", items);
        inject(service, "photoMapper", photos);
        UserInfo user = new UserInfo(); user.setId(7L);
        session = mockStatic(SessionUserUtils.class);
        session.when(SessionUserUtils::getUser).thenReturn(user);
        when(access.requireRole(true, false)).thenReturn(10L);
        EquipmentCameraEntity camera = new EquipmentCameraEntity(); camera.setId(30L); camera.setName("摄像头快照");
        when(access.requireCamera(20L, 30L)).thenReturn(camera);
        StoreEntity store = new StoreEntity(); store.setId(20L); store.setName("门店");
        when(access.requireStore(20L)).thenReturn(store);
        when(relations.lockCamera(30L)).thenReturn(30L);
        InspectionTemplateVO template = new InspectionTemplateVO(); template.setId(40L);
        InspectionCategoryVO category = new InspectionCategoryVO();
        List<InspectionItemVO> configured = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            InspectionItemVO item = new InspectionItemVO(); item.setId(100L + i);
            item.setScore(new int[]{5, 1, 0}[i]); item.setName("真实名称" + i); item.setStandard("真实标准");
            configured.add(item);
        }
        category.setItems(configured); template.setCategories(Collections.singletonList(category));
        when(cameras.getTemplate(20L, 30L)).thenReturn(template);
        when(templateService.getCurrentTemplate(10L)).thenReturn(template);
        when(templates.lockById(40L)).thenReturn(new InspectionTemplateEntity());
        doAnswer(call -> { InspectionRecordEntity record = call.getArgument(0); record.setId(50L); return 1; })
                .when(records).insert(any());
        doAnswer(call -> { InspectionRecordItemEntity item = call.getArgument(0); item.setId(200L + savedItems.size()); savedItems.add(item); return 1; })
                .when(items).insert(any());
        doAnswer(call -> { savedPhotos.add(call.getArgument(0)); return 1; }).when(photos).insert(any());
        dto = new InspectionRecordSubmitDTO(); dto.setStoreId(20L); dto.setEquipmentId(30L);
        dto.setSessionId(90L); dto.setDuration(61); dto.setSummary("巡店总结");
        dto.setSignInPhotoUrl("https://example.test/sign-in"); dto.setSignOutPhotoUrl("https://example.test/sign-out");
        dto.setStoreManagerSignUrl("https://example.test/manager"); dto.setInspectorSignUrl("https://example.test/inspector");
        dto.setItems(new ArrayList<>()); dto.setScore(999); dto.setTotalScore(999); dto.setTotalCount(999);
    }

    @AfterEach void close() { session.close(); }

    @Test void twoCamerasInOneSessionKeepUnqualifiedCountsSeparate() {
        InspectionTemplateVO template = cameras.getTemplate(20L, 30L);
        List<InspectionItemVO> configured = template.getCategories().get(0).getItems();
        for (long id = 103L; id <= 105L; id++) {
            InspectionItemVO item = new InspectionItemVO(); item.setId(id); item.setScore(16);
            configured.add(item);
        }
        EquipmentCameraEntity secondCamera = new EquipmentCameraEntity(); secondCamera.setId(31L);
        when(access.requireCamera(20L, 31L)).thenReturn(secondCamera);
        when(relations.lockCamera(31L)).thenReturn(31L);
        when(cameras.getTemplate(20L, 31L)).thenReturn(template);
        List<InspectionRecordEntity> savedRecords = new ArrayList<>();
        doAnswer(call -> {
            InspectionRecordEntity record = call.getArgument(0);
            record.setId(50L + savedRecords.size()); savedRecords.add(record); return 1;
        }).when(records).insert(any());
        dto.setUnqualifiedCount(4); // 客户端统计错误不能影响后端按明细计数。
        dto.setItems(Arrays.asList(result(100L, "unqualified"), result(101L, "unqualified"),
                result(102L, "unqualified"), result(103L, "qualified"),
                result(104L, "deducted"), result(105L, "not_applicable")));
        InspectionRecordVO first = service.submit(dto, "remote");
        when(records.selectOne(any())).thenReturn(savedRecords.get(0), null);
        dto.setEquipmentId(31L);
        dto.setItems(Arrays.asList(result(100L, "unqualified"), result(101L, "qualified"),
                result(102L, "qualified"), result(103L, "qualified"),
                result(104L, "qualified"), result(105L, "not_applicable")));
        InspectionRecordVO second = service.submit(dto, "remote");

        assertEquals(3, first.getUnqualifiedCount()); assertEquals(1, second.getUnqualifiedCount());
        assertEquals(1, first.getDeductedCount()); assertEquals(0, second.getDeductedCount());
        assertEquals(first.getSessionId(), second.getSessionId());
        assertEquals(30L, savedRecords.get(0).getEquipmentId());
        assertEquals(31L, savedRecords.get(1).getEquipmentId());
        assertEquals(Arrays.asList(3, 1), Arrays.asList(savedRecords.get(0).getUnqualifiedCount(),
                savedRecords.get(1).getUnqualifiedCount()));
        assertEquals(4, savedRecords.stream().mapToInt(InspectionRecordEntity::getUnqualifiedCount).sum());
        for (InspectionRecordEntity record : savedRecords) {
            assertEquals(record.getUnqualifiedCount().longValue(), savedItems.stream()
                    .filter(item -> record.getId().equals(item.getRecordId()))
                    .filter(item -> "unqualified".equals(item.getStatus())).count());
        }
    }

    private InspectionRecordItemDTO result(long id, String status) {
        InspectionRecordItemDTO result = new InspectionRecordItemDTO(); result.setItemId(id); result.setStatus(status);
        result.setActualScore(999); result.setItemScore(999); result.setItemName("伪造名称"); result.setItemStandard("伪造标准");
        return result;
    }

    @ParameterizedTest @ValueSource(strings = {"remote", "onsite"})
    void computesScoresAndSavesPhotosAfterItemId(String type) {
        InspectionRecordItemDTO first = result(100L, "deducted"); first.setPhotoUrls(Collections.singletonList("https://example.test/problem"));
        dto.setItems(Arrays.asList(first, result(101L, "deducted"), result(102L, "qualified")));
        dto.setSignInPhotoUrl("https://example.test/sign-in"); dto.setSignOutPhotoUrl("https://example.test/sign-out");
        InspectionRecordVO record = evaluate(type);
        assertEquals(67, record.getScore());
        assertEquals(100, record.getTotalScore());
        assertEquals(3, record.getCheckedCount()); assertEquals(3, record.getTotalCount());
        assertEquals(2, record.getDeductedCount()); assertEquals(type, record.getType());
        assertEquals("remote".equals(type) ? 30L : null, record.getEquipmentId());
        assertEquals("真实名称0", savedItems.get(0).getItemName()); assertEquals("真实标准", savedItems.get(0).getItemStandard());
        assertEquals(5, savedItems.get(0).getItemScore()); assertEquals(3, savedItems.get(0).getActualScore());
        assertEquals(1, savedItems.get(1).getActualScore()); assertEquals(0, savedItems.get(2).getActualScore());
        assertEquals(3, savedPhotos.size()); assertEquals(200L, savedPhotos.get(0).getRecordItemId());
        assertEquals(50L, savedPhotos.get(0).getRecordId()); assertEquals("remote".equals(type) ? 30L : null, savedPhotos.get(0).getEquipmentId());
        InOrder order = inOrder(records, items, photos);
        order.verify(records).insert(any()); order.verify(items).insert(any()); order.verify(photos).insert(any());
    }

    @ParameterizedTest @ValueSource(strings = {"remote", "onsite"})
    void omittedItemsScoreFullWithoutIncreasingCheckedCount(String type) {
        InspectionRecordVO record = evaluate(type);
        assertEquals(100, record.getScore());
        assertEquals(100, record.getTotalScore());
        assertEquals(0, record.getCheckedCount()); assertEquals(3, record.getQualifiedCount());
        assertEquals(3, savedItems.size());
    }

    @ParameterizedTest @ValueSource(strings = {"remote", "onsite"})
    void allNotApplicableIsZeroOverZero(String type) {
        dto.setItems(Arrays.asList(result(100L, "not_applicable"), result(101L, "not_applicable"), result(102L, "not_applicable")));
        InspectionRecordVO record = evaluate(type);
        assertEquals(0, record.getScore()); assertEquals(0, record.getTotalScore());
        assertEquals(3, record.getNotApplicableCount());
    }

    @ParameterizedTest @ValueSource(strings = {"remote", "onsite"})
    void omittedNotApplicableItemsKeepTheirStatusWithoutIncreasingCheckedCount(String type) {
        InspectionRecordEntity previous = new InspectionRecordEntity(); previous.setId(60L);
        when(records.selectOne(any())).thenReturn(null, previous);
        List<InspectionRecordItemEntity> history = new ArrayList<>();
        String[] statuses = {"not_applicable", "unqualified", "deducted"};
        for (int i = 0; i < statuses.length; i++) {
            InspectionRecordItemEntity item = new InspectionRecordItemEntity();
            item.setItemId(100L + i); item.setStatus(statuses[i]); history.add(item);
        }
        when(items.selectList(any())).thenReturn(history);

        InspectionRecordVO record = evaluate(type);

        assertEquals("not_applicable", savedItems.get(0).getStatus());
        assertEquals("qualified", savedItems.get(1).getStatus());
        assertEquals("qualified", savedItems.get(2).getStatus());
        assertEquals(100, record.getScore());
        assertEquals(100, record.getTotalScore());
        assertEquals(0, record.getCheckedCount()); assertEquals(1, record.getNotApplicableCount());
    }

    @ParameterizedTest @ValueSource(strings = {"remote", "onsite"})
    void explicitStatusOverridesNotApplicableMemory(String type) {
        InspectionRecordEntity previous = new InspectionRecordEntity(); previous.setId(60L);
        when(records.selectOne(any())).thenReturn(null, previous);
        InspectionRecordItemEntity old = new InspectionRecordItemEntity();
        old.setItemId(100L); old.setStatus("not_applicable");
        when(items.selectList(any())).thenReturn(Collections.singletonList(old));
        dto.setItems(Collections.singletonList(result(100L, "qualified")));

        InspectionRecordVO record = evaluate(type);

        assertEquals("qualified", savedItems.get(0).getStatus());
        assertEquals(100, record.getScore());
        assertEquals(100, record.getTotalScore());
        assertEquals(1, record.getCheckedCount()); assertEquals(0, record.getNotApplicableCount());
        // 下一次读取最新记录后，已改选的项不再默认为不适用。
        when(records.selectOne(any())).thenReturn(previous);
        when(items.selectList(any())).thenReturn(savedItems);
        when(access.requireRole(false, false)).thenReturn(10L);
        InspectionTemplateVO template = service.template(20L, "remote".equals(type) ? 30L : null, type);
        assertEquals("qualified", template.getCategories().get(0).getItems().get(0).getLastStatus());
    }

    @ParameterizedTest @ValueSource(strings = {"remote", "onsite"})
    void notApplicableSortsLastWithinEachCategoryAndKeepsTemplateOrder(String type) {
        when(access.requireRole(false, false)).thenReturn(10L);
        InspectionTemplateVO current = cameras.getTemplate(20L, 30L);
        InspectionCategoryVO second = new InspectionCategoryVO();
        InspectionItemVO fourth = new InspectionItemVO(); fourth.setId(103L); fourth.setScore(8);
        InspectionItemVO fifth = new InspectionItemVO(); fifth.setId(104L); fifth.setScore(9);
        second.setItems(new ArrayList<>(Arrays.asList(fourth, fifth)));
        current.setCategories(Arrays.asList(current.getCategories().get(0), second));
        InspectionRecordEntity previous = new InspectionRecordEntity(); previous.setId(60L);
        when(records.selectOne(any())).thenReturn(previous);
        List<InspectionRecordItemEntity> history = new ArrayList<>();
        for (long id : new long[]{100L, 102L, 103L}) {
            InspectionRecordItemEntity item = new InspectionRecordItemEntity();
            item.setItemId(id); item.setStatus("not_applicable"); history.add(item);
        }
        when(items.selectList(any())).thenReturn(history);

        InspectionTemplateVO template = service.template(20L, "remote".equals(type) ? 30L : null, type);

        List<InspectionItemVO> firstItems = template.getCategories().get(0).getItems();
        assertEquals(Arrays.asList(101L, 100L, 102L), Arrays.asList(
                firstItems.get(0).getId(), firstItems.get(1).getId(), firstItems.get(2).getId()));
        assertNull(firstItems.get(0).getLastStatus());
        assertEquals("not_applicable", firstItems.get(1).getLastStatus());
        assertTrue(firstItems.get(1).getLastQualified());
        assertEquals(5, firstItems.get(1).getScore());
        assertEquals(104L, second.getItems().get(0).getId());
        assertEquals(103L, second.getItems().get(1).getId());
        assertEquals(8, second.getItems().get(1).getScore());
    }

    @ParameterizedTest @ValueSource(strings = {"remote", "onsite"})
    void noHistoryKeepsTemplateOrderAndHasNoDefaultStatus(String type) {
        when(access.requireRole(false, false)).thenReturn(10L);
        InspectionTemplateVO template = service.template(20L, "remote".equals(type) ? 30L : null, type);
        List<InspectionItemVO> configured = template.getCategories().get(0).getItems();
        assertEquals(100L, configured.get(0).getId()); assertEquals(101L, configured.get(1).getId());
        assertEquals(102L, configured.get(2).getId());
        configured.forEach(item -> { assertNull(item.getLastStatus()); assertTrue(item.getLastQualified()); });
        verifyNoInteractions(items);
    }

    @ParameterizedTest @ValueSource(strings = {"remote", "onsite"})
    void rejectsInvalidItemsAndTypeBeforeWriting(String type) {
        dto.setItems(Arrays.asList(result(100L, "qualified"), result(100L, "qualified")));
        assertThrows(ServiceException.class, () -> evaluate(type));
        dto.setItems(Collections.singletonList(result(999L, "qualified")));
        assertThrows(ServiceException.class, () -> evaluate(type));
        dto.setItems(Collections.singletonList(result(100L, "unknown")));
        assertThrows(ServiceException.class, () -> evaluate(type));
        dto.setItems(Collections.singletonList(result(100L, null)));
        assertThrows(ServiceException.class, () -> evaluate(type));
        verify(records, never()).insert(any());
    }

    @ParameterizedTest @ValueSource(strings = {"remote", "onsite"})
    void rejectsEmptySnapshot(String type) {
        when(cameras.getTemplate(20L, 30L)).thenReturn(null);
        when(templateService.getCurrentTemplate(10L)).thenReturn(null);
        assertThrows(ServiceException.class, () -> evaluate(type));
        InspectionTemplateVO empty = new InspectionTemplateVO(); empty.setId(40L); empty.setCategories(Collections.emptyList());
        when(cameras.getTemplate(20L, 30L)).thenReturn(empty);
        when(templateService.getCurrentTemplate(10L)).thenReturn(empty);
        assertThrows(ServiceException.class, () -> evaluate(type));
        verify(records, never()).insert(any());
    }

    @Test void photoFailurePropagatesForTransactionRollback() throws Exception {
        dto.setSignInPhotoUrl("https://example.test/sign-in");
        when(photos.insert(any())).thenThrow(new ServiceException("照片保存失败"));
        assertThrows(ServiceException.class, () -> evaluate("remote"));
        assertArrayEquals(new Class<?>[]{Exception.class}, InspectionSubmissionService.class
                .getMethod("submit", InspectionRecordSubmitDTO.class, String.class)
                .getAnnotation(org.springframework.transaction.annotation.Transactional.class).rollbackFor());
        // 数据库实际回滚需隔离库验证；此检查只证明异常传播和事务边界。
    }

    @Test void unlinkedRemoteCameraReadsAndSubmitsFullTemplate() {
        InspectionCameraService cameraService = new InspectionCameraService();
        inject(cameraService, "access", access);
        inject(cameraService, "templateService", templateService);
        inject(cameraService, "relationMapper", relations);
        inject(service, "cameraService", cameraService);
        when(access.requireRole(false, false)).thenReturn(10L);
        when(relations.selectList(any())).thenReturn(Collections.emptyList());
        com.unicom.video_server.controller.RemoteInspectionController controller =
                new com.unicom.video_server.controller.RemoteInspectionController();
        inject(controller, "submissionService", service);
        assertEquals(3, InspectionCameraService.allItems(controller.template(20L, 30L).getData()).size());
        dto.setItems(Collections.singletonList(result(100L, "unqualified")));
        InspectionRecordVO record = controller.submit(dto).getData();
        assertEquals(3, record.getTotalCount()); assertEquals(1, record.getCheckedCount());
        assertEquals(67, record.getScore()); assertEquals(100, record.getTotalScore());
        assertEquals(3, savedItems.size());
        verify(relations, never()).insert(any());
    }

    private InspectionRecordVO evaluate(String type) {
        dto.setEquipmentId("onsite".equals(type) ? null : 30L);
        return service.submit(dto, type);
    }

    @Test void groupsTwoCamerasWithoutSessionLifecycle() {
        InspectionRecordVO first = service.submit(dto, "remote");
        InspectionRecordEntity existing = new InspectionRecordEntity();
        existing.setStoreId(20L); existing.setInspectorId(7L); existing.setType("remote");
        when(records.selectOne(any())).thenReturn(existing);
        EquipmentCameraEntity second = new EquipmentCameraEntity(); second.setId(31L); second.setName("第二台");
        when(access.requireCamera(20L, 31L)).thenReturn(second); when(relations.lockCamera(31L)).thenReturn(31L);
        InspectionTemplateVO template = cameras.getTemplate(20L, 30L);
        InspectionCategoryVO category = template.getCategories().get(0);
        category.setItems(new ArrayList<>(category.getItems().subList(0, 1)));
        when(cameras.getTemplate(20L, 31L)).thenReturn(template);
        dto.setEquipmentId(31L);
        InspectionRecordVO next = service.submit(dto, "remote");
        assertEquals(90L, first.getSessionId()); assertEquals(first.getSessionId(), next.getSessionId());
        assertEquals(30L, first.getEquipmentId()); assertEquals(31L, next.getEquipmentId());
        assertEquals(100, first.getScore()); assertEquals(100, next.getScore());
        assertEquals(100, first.getTotalScore()); assertEquals(100, next.getTotalScore());
        assertEquals(3, first.getTotalCount()); assertEquals(1, next.getTotalCount());
        verify(records, times(2)).insert(any());
    }

    @ParameterizedTest @ValueSource(strings = {"remote", "onsite"})
    void excludesNotApplicableAndNormalizesToHundred(String type) {
        InspectionCategoryVO category = cameras.getTemplate(20L, 30L).getCategories().get(0);
        InspectionItemVO fourth = new InspectionItemVO(); fourth.setId(103L);
        category.getItems().add(fourth);
        category.getItems().forEach(item -> item.setScore(25));
        dto.setItems(Arrays.asList(result(100L, "qualified"), result(101L, "qualified"),
                result(102L, "unqualified"), result(103L, "not_applicable")));

        InspectionRecordVO record = evaluate(type);

        assertEquals(67, record.getScore()); assertEquals(100, record.getTotalScore());
        assertEquals(1, record.getNotApplicableCount()); assertEquals(4, record.getCheckedCount());
        assertEquals(0, savedItems.get(3).getActualScore());
        org.mockito.ArgumentCaptor<InspectionRecordEntity> stored = org.mockito.ArgumentCaptor.forClass(InspectionRecordEntity.class);
        verify(records).insert(stored.capture());
        assertEquals(67, stored.getValue().getScore()); assertEquals(100, stored.getValue().getTotalScore());
    }

    @ParameterizedTest @ValueSource(longs = {100L, 101L, 102L})
    void cameraScoreUsesActualItemScores(long failedId) {
        List<InspectionRecordItemDTO> results = new ArrayList<>();
        for (long id = 100L; id <= 102L; id++) {
            results.add(result(id, id == failedId ? "unqualified" : "qualified"));
        }
        dto.setItems(results);
        InspectionRecordVO record = evaluate("remote");
        assertEquals(failedId == 100L ? 17 : failedId == 101L ? 83 : 100, record.getScore());
        assertEquals(100, record.getTotalScore());
    }

    @ParameterizedTest @ValueSource(strings = {"remote", "onsite"})
    void deductedItemUsesRoundedDetailScoreAndExcludesNotApplicable(String type) {
        List<InspectionItemVO> configured = cameras.getTemplate(20L, 30L).getCategories().get(0).getItems();
        for (int i = 0; i < configured.size(); i++) configured.get(i).setScore(new int[]{33, 33, 34}[i]);
        dto.setItems(Arrays.asList(result(100L, "deducted"), result(101L, "qualified"),
                result(102L, "not_applicable")));
        InspectionRecordVO record = evaluate(type);
        assertEquals(17, savedItems.get(0).getActualScore());
        assertEquals(0, savedItems.get(2).getActualScore());
        assertEquals(76, record.getScore()); assertEquals(100, record.getTotalScore());
    }

    @ParameterizedTest @ValueSource(strings = {"remote", "onsite"})
    void sixItemsWithLastDeductedScoreNinety(String type) {
        InspectionTemplateVO template = templateService.getCurrentTemplate(10L);
        List<InspectionItemVO> configured = template.getCategories().get(0).getItems();
        for (long id = 103L; id <= 105L; id++) {
            InspectionItemVO item = new InspectionItemVO(); item.setId(id); configured.add(item);
        }
        for (int i = 0; i < configured.size(); i++) configured.get(i).setScore(i == 5 ? 20 : 16);
        // 使用真实摄像头模板分配链路，验证明细整数余数和记录最终分数一致。
        InspectionCameraService cameraService = new InspectionCameraService();
        inject(cameraService, "access", access);
        inject(cameraService, "templateService", templateService);
        inject(cameraService, "relationMapper", relations);
        inject(service, "cameraService", cameraService);
        when(access.requireRole(false, false)).thenReturn(10L);
        List<InspectionCameraItemRelationEntity> links = new ArrayList<>();
        List<InspectionRecordItemDTO> results = new ArrayList<>();
        for (long id = 100L; id <= 105L; id++) {
            InspectionCameraItemRelationEntity link = new InspectionCameraItemRelationEntity(); link.setItemId(id);
            links.add(link);
            results.add(result(id, id == 105L ? "deducted" : "qualified"));
        }
        when(relations.selectList(any())).thenReturn(links);
        dto.setItems(results);

        InspectionRecordVO record = evaluate(type);

        for (int i = 0; i < 5; i++) {
            assertEquals(16, savedItems.get(i).getItemScore());
            assertEquals(16, savedItems.get(i).getActualScore());
        }
        assertEquals(20, savedItems.get(5).getItemScore());
        assertEquals(10, savedItems.get(5).getActualScore());
        assertEquals(90, savedItems.stream().mapToInt(InspectionRecordItemEntity::getActualScore).sum());
        assertEquals(90, record.getScore()); assertEquals(100, record.getTotalScore());
        org.mockito.ArgumentCaptor<InspectionRecordEntity> stored = org.mockito.ArgumentCaptor.forClass(InspectionRecordEntity.class);
        verify(records).insert(stored.capture());
        assertEquals(90, stored.getValue().getScore());
    }

    @Test void rejectsReusingSessionAcrossOwnerStoreTypeAndDuplicateCamera() {
        InspectionRecordEntity existing = new InspectionRecordEntity();
        existing.setStoreId(21L); existing.setInspectorId(7L); existing.setType("remote");
        when(records.selectOne(any())).thenReturn(existing);
        assertThrows(ServiceException.class, () -> service.submit(dto, "remote"));
        existing.setStoreId(20L); existing.setInspectorId(8L);
        assertThrows(ServiceException.class, () -> service.submit(dto, "remote"));
        existing.setInspectorId(7L); existing.setType("onsite");
        assertThrows(ServiceException.class, () -> service.submit(dto, "remote"));
        existing.setType("remote"); when(records.selectCount(any())).thenReturn(1);
        assertThrows(ServiceException.class, () -> service.submit(dto, "remote"));
        verify(records, never()).insert(any());
    }

    @Test void validatesSessionCameraRoleAndOnsiteConfirmationBeforeWriting() {
        dto.setSessionId(null); assertThrows(ServiceException.class, () -> service.submit(dto, "remote"));
        dto.setSessionId(0L); assertThrows(ServiceException.class, () -> service.submit(dto, "remote"));
        dto.setSessionId(90L); dto.setEquipmentId(null);
        assertThrows(ServiceException.class, () -> service.submit(dto, "remote"));
        dto.setSummary(" "); assertThrows(ServiceException.class, () -> service.submit(dto, "onsite")); dto.setSummary("总结");
        dto.setStoreManagerSignUrl(null); assertThrows(ServiceException.class, () -> service.submit(dto, "onsite")); dto.setStoreManagerSignUrl("manager");
        dto.setInspectorSignUrl(null); assertThrows(ServiceException.class, () -> service.submit(dto, "onsite")); dto.setInspectorSignUrl("inspector");
        dto.setSignOutPhotoUrl(null); assertThrows(ServiceException.class, () -> service.submit(dto, "onsite")); dto.setSignOutPhotoUrl("out");
        dto.setSignInPhotoUrl(null); assertThrows(ServiceException.class, () -> service.submit(dto, "onsite")); dto.setSignInPhotoUrl("in");
        dto.setEquipmentId(30L); assertThrows(ServiceException.class, () -> service.submit(dto, "onsite"));
        dto.setType("onsite"); assertThrows(ServiceException.class, () -> service.submit(dto, "remote")); dto.setType(null);
        when(access.requireRole(true, false)).thenThrow(new ServiceException("无权限"));
        assertThrows(ServiceException.class, () -> service.submit(dto, "remote"));
        verify(records, never()).insert(any());
    }

    @Test void onsiteUsesFullTemplateWithoutReadingCamera() {
        dto.setEquipmentId(null); InspectionRecordVO result = service.submit(dto, "onsite");
        assertNull(result.getEquipmentId()); assertEquals(3, result.getTotalCount());
        assertEquals(90L, result.getSessionId());
        verifyNoInteractions(cameras, relations); verify(templateService, times(2)).getCurrentTemplate(10L);
    }

    @ParameterizedTest @ValueSource(strings = {"remote", "onsite"})
    void lastQualifiedUsesPlaceAndTypeAcrossInspectors(String type) {
        when(access.requireRole(false, false)).thenReturn(10L);
        InspectionTemplateService templateService = mock(InspectionTemplateService.class);
        inject(service, "templateService", templateService);
        InspectionTemplateVO current = cameras.getTemplate(20L, 30L);
        when(templateService.getCurrentTemplate(10L)).thenReturn(current);
        InspectionRecordEntity previous = new InspectionRecordEntity(); previous.setId(60L);
        when(records.selectOne(any())).thenReturn(previous);
        InspectionRecordItemEntity result = new InspectionRecordItemEntity(); result.setItemId(100L); result.setStatus("unqualified");
        when(items.selectList(any())).thenReturn(Collections.singletonList(result));
        try (MockedStatic<com.unicom.video_server.utils.SessionRoleUtils> role = mockStatic(com.unicom.video_server.utils.SessionRoleUtils.class)) {
            role.when(com.unicom.video_server.utils.SessionRoleUtils::getCurrentRole).thenReturn("inspector");
            InspectionTemplateVO template = service.template(20L, "remote".equals(type) ? 30L : null, type);
            assertFalse(template.getCategories().get(0).getItems().get(0).getLastQualified());
            assertEquals("unqualified", template.getCategories().get(0).getItems().get(0).getLastStatus());
            org.mockito.ArgumentCaptor<com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<InspectionRecordEntity>> query = org.mockito.ArgumentCaptor.forClass(com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper.class);
            verify(records).selectOne(query.capture());
            String sql = query.getValue().getSqlSegment();
            assertEquals("remote".equals(type), sql.contains("equipment_id")); assertTrue(sql.contains("store_id"));
            assertTrue(sql.contains("enterprise_id")); assertFalse(sql.contains("inspector_id")); assertTrue(sql.contains("type"));
            assertEquals("remote".equals(type), query.getValue().getParamNameValuePairs().containsValue(30L));
            assertTrue(query.getValue().getParamNameValuePairs().containsValue(type));
            assertTrue(query.getValue().getParamNameValuePairs().containsValue("completed"));
            assertTrue(sql.contains("ORDER BY create_time DESC,id DESC"));
            assertTrue(sql.contains("LIMIT 1"));
        }
    }
}
