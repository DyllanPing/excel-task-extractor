package com.unicom.video_server.service;

import com.unicom.handler.ServiceException;
import com.unicom.video_server.dto.*;
import com.unicom.video_server.entity.*;
import com.unicom.video_server.mapper.*;
import com.unicom.video_server.service.impl.InspectionTemplateServiceImpl;
import com.unicom.video_server.utils.InspectionScoreUtils;
import org.junit.jupiter.api.Test;
import static com.unicom.video_server.service.InspectionTestSupport.inject;
import java.util.*;
import java.util.stream.Collectors;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class InspectionTemplateTest {
    @Test void distributesRemainderToLastAndHandlesZeroAndMoreItemsThanPoints() {
        assertEquals(Arrays.asList(33, 33, 34), shares(100, 3));
        assertEquals(Arrays.asList(3, 3, 3, 3, 3, 3, 3, 4), shares(25, 8));
        assertEquals(Arrays.asList(6, 6, 6, 7), shares(25, 4));
        assertEquals(Arrays.asList(0, 0, 0, 2), shares(2, 4));
        assertEquals(0, InspectionScoreUtils.share(100, 0, 0));
    }

    private List<Integer> shares(int total, int count) {
        List<Integer> values = new ArrayList<>();
        for (int i = 0; i < count; i++) values.add(InspectionScoreUtils.share(total, count, i));
        return values;
    }

    @Test void initializesFourCategoriesTwentySourceItemsAndIsIdempotent() {
        InspectionEnterpriseService service = new InspectionEnterpriseService();
        EnterpriseMapper enterprises = mock(EnterpriseMapper.class);
        UserInspectionRoleMapper roles = mock(UserInspectionRoleMapper.class);
        InspectionTemplateMapper templates = mock(InspectionTemplateMapper.class);
        InspectionCategoryMapper categories = mock(InspectionCategoryMapper.class);
        InspectionItemMapper items = mock(InspectionItemMapper.class);
        inject(service, "enterpriseMapper", enterprises);
        inject(service, "roleMapper", roles);
        inject(service, "templateMapper", templates);
        inject(service, "categoryMapper", categories);
        inject(service, "itemMapper", items);
        when(enterprises.lockUser(7L)).thenReturn(7L);
        when(enterprises.selectById(7L)).thenReturn(null, new EnterpriseEntity());
        List<InspectionCategoryEntity> savedCategories = new ArrayList<>();
        List<InspectionItemEntity> savedItems = new ArrayList<>();
        doAnswer(call -> { InspectionTemplateEntity template = call.getArgument(0); template.setId(10L); return 1; }).when(templates).insert(any());
        doAnswer(call -> { InspectionCategoryEntity category = call.getArgument(0); category.setId(20L + savedCategories.size()); savedCategories.add(category); return 1; }).when(categories).insert(any());
        doAnswer(call -> { savedItems.add(call.getArgument(0)); return 1; }).when(items).insert(any());
        service.initialize(7L, "示例企业"); service.initialize(7L, "示例企业");
        verify(enterprises, times(1)).insert(any()); verify(roles, times(1)).insert(any());
        org.mockito.ArgumentCaptor<InspectionTemplateEntity> template = org.mockito.ArgumentCaptor.forClass(InspectionTemplateEntity.class);
        verify(templates).insert(template.capture());
        assertEquals("默认模板", template.getValue().getName()); assertEquals("通用零售", template.getValue().getIndustry());
        assertEquals(1, template.getValue().getIsCurrent()); assertEquals(1, template.getValue().getIsDefault());
        assertEquals(4, savedCategories.size()); assertEquals(20, savedItems.size());
        assertEquals(Arrays.asList("环境卫生", "店铺环境", "服务接待", "安全管理"), savedCategories.stream().map(InspectionCategoryEntity::getName).collect(Collectors.toList()));
        assertEquals(100, savedItems.stream().mapToInt(InspectionItemEntity::getScore).sum());
        assertTrue(savedItems.stream().allMatch(item -> item.getStandard() != null && !item.getStandard().isEmpty()));
        assertEquals(4, savedItems.get(7).getScore()); assertEquals(7, savedItems.get(11).getScore());
    }

    @Test void defaultSeedMatchesConfirmedNamesStandardsAndScores() {
        InspectionEnterpriseService service = new InspectionEnterpriseService();
        EnterpriseMapper enterprises = mock(EnterpriseMapper.class);
        UserInspectionRoleMapper roles = mock(UserInspectionRoleMapper.class);
        InspectionTemplateMapper templates = mock(InspectionTemplateMapper.class);
        InspectionCategoryMapper categories = mock(InspectionCategoryMapper.class);
        InspectionItemMapper items = mock(InspectionItemMapper.class);
        inject(service, "enterpriseMapper", enterprises);
        inject(service, "roleMapper", roles);
        inject(service, "templateMapper", templates);
        inject(service, "categoryMapper", categories);
        inject(service, "itemMapper", items);
        when(enterprises.lockUser(7L)).thenReturn(7L);
        when(enterprises.selectById(7L)).thenReturn(null);
        doAnswer(call -> { InspectionTemplateEntity value = call.getArgument(0); value.setId(10L); return 1; }).when(templates).insert(any());
        doAnswer(call -> { InspectionCategoryEntity value = call.getArgument(0); value.setId(20L); return 1; }).when(categories).insert(any());
        List<InspectionItemEntity> actual = new ArrayList<>();
        doAnswer(call -> { actual.add(call.getArgument(0)); return 1; }).when(items).insert(any());

        service.initialize(7L, "示例企业");

        String[][] expected = {
                {"门头灯箱干净无灰尘", "门头灯箱干净无灰尘，门头灯按时开启关闭（8:00-17:00关闭状态）", "3"},
                {"地面整洁无垃圾", "地面无污渍、无杂物、无积水", "3"},
                {"垃圾篓无溢出", "垃圾篓内垃圾不超过2/3，周围地面无垃圾", "3"},
                {"货架无灰尘", "货架表面、商品表面无明显灰尘", "3"},
                {"门口整洁度", "门口无杂物、无污渍、无积水", "3"},
                {"店内照明正常", "所有照明灯正常开启，无损坏", "3"},
                {"温度舒适度", "空调温度适宜（夏季24-26℃，冬季18-22℃）", "3"},
                {"通风良好无异味", "店内空气清新，无异味", "4"},
                {"货架整齐度", "货架商品摆放整齐，正面朝外，丰满度达标", "6"},
                {"价格标签完整", "所有商品均有价格标签，标签清晰无破损", "6"},
                {"促销物料规范", "活动海报张贴规范整齐符合公司张贴标准，要求无污染、无褪色、无破损", "6"},
                {"收银台整齐规范", "收银台整齐规范摆放，不得随意张贴小纸条及非公司下发的物料，收银台下方线路整齐", "7"},
                {"营业员形象要求", "头发标准：不染夸张颜色，不留奇异发型，不披头散发；着装标准：穿配应季工服，不穿拖鞋上班；站姿标准：站立有序，不手插口袋，不双手抱胸，不倚靠货架", "6"},
                {"服务用语规范", "顾客进离店必须使用服务用语：欢迎语、目光友善、语调适中；欢迎语：欢迎光临XXXX", "6"},
                {"员工仪容仪表", "员工着装整洁，佩戴工牌，精神面貌良好", "6"},
                {"服务态度", "主动问候顾客，耐心解答问题，无冷漠/不耐烦行为", "7"},
                {"消防通道畅通", "消防通道无堵塞，消防标识清晰可见", "6"},
                {"监控设备正常", "店内监控设备正常运行，画面清晰", "6"},
                {"用电安全", "电线无裸露、无乱拉乱接，配电箱关闭", "6"},
                {"灭火器检查", "灭火器在有效期内，压力正常，摆放位置正确", "7"}
        };
        assertEquals(expected.length, actual.size());
        for (int i = 0; i < expected.length; i++) {
            assertEquals(expected[i][0], actual.get(i).getName(), "name[" + i + "]");
            assertEquals(expected[i][1], actual.get(i).getStandard(), "standard[" + i + "]");
            assertEquals(Integer.parseInt(expected[i][2]), actual.get(i).getScore(), "score[" + i + "]");
        }
    }

    @Test void firstOldTemplateItemEditRecalculatesWholeTemplateThenOnlyItsCategory() {
        InspectionTemplateServiceImpl service = new InspectionTemplateServiceImpl();
        InspectionTemplateMapper templates = mock(InspectionTemplateMapper.class);
        InspectionCategoryMapper categories = mock(InspectionCategoryMapper.class);
        InspectionItemMapper items = mock(InspectionItemMapper.class);
        InspectionAccessService access = mock(InspectionAccessService.class);
        inject(service, "templateMapper", templates);
        inject(service, "categoryMapper", categories);
        inject(service, "itemMapper", items);
        inject(service, "accessService", access);
        when(access.requireRole(false, true)).thenReturn(7L);
        InspectionTemplateEntity template = new InspectionTemplateEntity(); template.setId(10L); template.setEnterpriseId(7L); template.setScoreVersion(0);
        when(templates.selectById(10L)).thenReturn(template); when(templates.lockById(10L)).thenReturn(template);
        List<InspectionCategoryEntity> configured = new ArrayList<>();
        List<InspectionItemEntity> configuredItems = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            InspectionCategoryEntity category = new InspectionCategoryEntity(); category.setId(20L + i); category.setTemplateId(10L); configured.add(category);
            InspectionItemEntity item = new InspectionItemEntity(); item.setId(30L + i); item.setCategoryId(category.getId()); item.setScore(4); configuredItems.add(item);
        }
        when(categories.selectList(any())).thenReturn(configured);
        when(categories.selectById(20L)).thenReturn(configured.get(0)); when(items.selectById(30L)).thenReturn(configuredItems.get(0));
        when(items.selectList(any())).thenReturn(Collections.singletonList(configuredItems.get(0)), Collections.singletonList(configuredItems.get(1)), Collections.singletonList(configuredItems.get(2)), Collections.singletonList(configuredItems.get(0)));
        InspectionItemSaveDTO dto = new InspectionItemSaveDTO(); dto.setCategoryId(20L); dto.setName("编辑"); dto.setScore(999);
        service.updateItem(30L, dto);
        assertEquals(Arrays.asList(33, 33, 34), configuredItems.stream().map(InspectionItemEntity::getScore).collect(Collectors.toList()));
        assertEquals(1, template.getScoreVersion());
        clearInvocations(categories, items);
        service.updateItem(30L, dto);
        verify(categories, times(1)).updateById(configured.get(0)); verify(categories, never()).updateById(configured.get(1));
        assertEquals(33, configuredItems.get(0).getScore());
        when(access.requireRole(false, true)).thenReturn(999L);
        clearInvocations(items, templates);
        assertThrows(ServiceException.class, () -> service.updateItem(30L, dto));
        verify(items, never()).updateById(any()); verify(templates, never()).lockById(anyLong());
    }
}
