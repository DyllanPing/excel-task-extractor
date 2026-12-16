package com.unicom.video_server.service.impl;

import com.unicom.handler.ServiceException;
import com.unicom.video_server.dto.PageDeviceDTO;
import com.unicom.video_server.mapper.EquipmentCameraMapper;
import com.unicom.video_server.vo.PageDeviceVO;
import com.unicom.video_server.vo.PageDeviceExportVO;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class DeviceQueryEnhancementTest {
    @Test void bothSqlsKeepAuthorizationAndExactTypesWithLegacyFallback() throws Exception {
        Configuration config = new Configuration(); config.setMapUnderscoreToCamelCase(true);
        String file = "mapper/EquipmentCameraMapper.xml";
        try (InputStream input = getClass().getClassLoader().getResourceAsStream(file)) {
            assertNotNull(input); new XMLMapperBuilder(input, config, file, config.getSqlFragments()).parse();
        }
        for (String method : Arrays.asList("pageDevice", "listDeviceForExport")) {
            for (List<Integer> types : Arrays.asList(Arrays.asList(0), Arrays.asList(0, 1), Arrays.asList(1, 2), Collections.<Integer>emptyList())) {
                Map<String, Object> params = new HashMap<>();
                params.put("resourceTypeIds", types); params.put("resource", "legacy");
                params.put("regionIds", Arrays.asList("outside")); params.put("regionId", "4301"); params.put("isCountyAccount", false);
                String sql = config.getMappedStatement(EquipmentCameraMapper.class.getName() + "." + method)
                        .getBoundSql(params).getSql().replaceAll("\\s+", " ");
                assertTrue(sql.contains("ec.area_code LIKE CONCAT(?, '%')"));
                assertTrue(sql.contains("su.region_id LIKE CONCAT(?, '%')"));
                assertTrue(sql.contains("ec.area_code in"));
                assertTrue(sql.contains("CASE WHEN ec.push_status = 1 THEN"));
                assertTrue(sql.contains("dpt.equipment_camera_id = ec.id"));
                assertTrue(sql.contains("dpt.task_status = 2"));
                assertTrue(sql.contains("dpt.enterprise_name IS NOT NULL"));
                assertTrue(sql.contains("dpt.enterprise_name <> '' ORDER BY dpt.id DESC LIMIT 1"));
                assertFalse(sql.contains("FROM enterprise"));
                assertFalse(sql.contains("user_inspection_role"));
                if ("listDeviceForExport".equals(method)) assertTrue(sql.startsWith("SELECT DISTINCT "));
                assertEquals(!types.isEmpty(), sql.contains("OR EXISTS (SELECT 1 FROM device_resource"));
                assertEquals(types.isEmpty(), sql.contains("LIKE CONCAT('%',?,'%')"));
                assertFalse(sql.contains("legacy"));
                if (!types.isEmpty()) {
                    assertTrue(sql.contains("dr.delete_status = 0"));
                    assertTrue(sql.contains("product.delete_status = 0"));
                    assertTrue(sql.contains("bound.resource_type = 3 AND dr.resource_type_id IS NULL"));
                }
                params.put("isCountyAccount", true); params.put("regionId", "430101");
                sql = config.getMappedStatement(EquipmentCameraMapper.class.getName() + "." + method).getBoundSql(params).getSql();
                assertTrue(sql.contains("ec.area_code = ? AND su.region_id = ?"));
            }
        }
    }

    @Test void serviceUsesSameTrustedScopeAndRejectsInvalidTypes() throws Exception {
        EquipmentCameraServiceImpl service = new EquipmentCameraServiceImpl();
        ResourcePackageServiceImpl resources = mock(ResourcePackageServiceImpl.class);
        EquipmentCameraMapper mapper = mock(EquipmentCameraMapper.class);
        inject(service, "resourcePackageService", resources); inject(service, "equipmentCameraMapper", mapper);
        when(resources.currentResourceRegion()).thenReturn("430101");
        PageDeviceDTO dto = new PageDeviceDTO(); dto.setPageNum(1); dto.setPageSize(10);
        for (List<Integer> types : Arrays.asList(Arrays.asList(0), Arrays.asList(0, 1), Arrays.asList(1, 2))) {
            dto.setResourceTypeIds(types);
            service.pageDevice(dto); service.listDeviceForExport(dto);
            verify(resources, times(2)).currentResourceRegion();
            verify(mapper).pageDevice(any(), isNull(), isNull(), isNull(), isNull(), isNull(), isNull(), isNull(),
                    eq(types), eq(Collections.emptyList()), isNull(), eq("430101"), eq(true));
            verify(mapper).listDeviceForExport(isNull(), isNull(), isNull(), isNull(), isNull(), isNull(), isNull(),
                    eq(types), eq(Collections.emptyList()), isNull(), eq("430101"), eq(true), anyString());
            clearInvocations(resources, mapper);
        }
        for (List<Integer> invalid : Arrays.asList(Arrays.asList(-1), Arrays.asList((Integer) null), Collections.nCopies(101, 0))) {
            dto.setResourceTypeIds(invalid);
            assertThrows(ServiceException.class, () -> service.pageDevice(dto));
            assertThrows(ServiceException.class, () -> service.listDeviceForExport(dto));
        }
        dto.setResourceTypeIds(null);
        when(resources.currentResourceRegion()).thenThrow(new ServiceException("无法确认账号辖区"));
        assertThrows(ServiceException.class, () -> service.pageDevice(dto));
        assertThrows(ServiceException.class, () -> service.listDeviceForExport(dto));
        verifyNoInteractions(mapper);
    }

    @Test void requestValidationAllowsZeroAndKeepsInvalidTypesRejected() {
        try (javax.validation.ValidatorFactory factory = javax.validation.Validation.buildDefaultValidatorFactory()) {
            javax.validation.Validator validator = factory.getValidator();
            PageDeviceDTO dto = new PageDeviceDTO();
            assertTrue(validator.validate(dto).isEmpty());
            for (List<Integer> types : Arrays.asList(Arrays.asList(0), Arrays.asList(0, 1), Collections.<Integer>emptyList(), Collections.nCopies(100, 0))) {
                dto.setResourceTypeIds(types);
                assertTrue(validator.validate(dto).isEmpty());
            }
            for (List<Integer> invalid : Arrays.asList(Arrays.asList(-1), Arrays.asList((Integer) null), Collections.nCopies(101, 0))) {
                dto.setResourceTypeIds(invalid);
                assertFalse(validator.validate(dto).isEmpty());
            }
        }
    }

    @Test void exportCopiesEnterpriseAndKeepsMissingValueNull() {
        PageDeviceVO row = new PageDeviceVO();
        assertNull(export(row).getEnterpriseName());
        row.setEnterpriseName("测试企业"); assertEquals("测试企业", export(row).getEnterpriseName());
    }

    private PageDeviceExportVO export(PageDeviceVO row) {
        return PageDeviceExportVO.convertToExportVO(row, "", "", "", "", "", "");
    }
    private void inject(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name); field.setAccessible(true); field.set(target, value);
    }
}
