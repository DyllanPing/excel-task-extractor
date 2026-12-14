package com.unicom.video_server.service.impl;

import com.unicom.video_server.dto.DeviceDTO;
import com.unicom.video_server.dto.GroupWithDevicesDTO;
import com.unicom.video_server.mapper.EquipmentCameraMapper;
import com.unicom.video_server.vo.PageDeviceVO;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.InputStream;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GroupInfoServiceTest {
    @Test
    void listUserDevicesReturnsFullRowsAndKeepsGroupOrderAndDuplicates() {
        GroupInfoServiceImpl service = spy(new GroupInfoServiceImpl());
        EquipmentCameraMapper mapper = mock(EquipmentCameraMapper.class);
        ReflectionTestUtils.setField(service, "equipmentCameraMapper", mapper);
        DeviceDTO first = new DeviceDTO();
        first.setId("device-1");
        DeviceDTO second = new DeviceDTO();
        second.setId("device-2");
        GroupWithDevicesDTO group = new GroupWithDevicesDTO();
        group.setChildren(Arrays.asList(first, second, first));
        doReturn(Collections.singletonList(group)).when(service).getGroupsWithDevices(7L);
        PageDeviceVO firstRow = new PageDeviceVO().setId("device-1").setSerialNumber("SN-1")
                .setEnterpriseName("测试企业").setPushMclz(true);
        PageDeviceVO secondRow = new PageDeviceVO().setId("device-2").setUsername("owner");
        when(mapper.listDeviceByIds(Arrays.asList("device-1", "device-2", "device-1")))
                .thenReturn(Arrays.asList(secondRow, firstRow));

        assertEquals(Arrays.asList(firstRow, secondRow, firstRow), service.listUserDevices(7L));
        verify(service).getGroupsWithDevices(7L);
    }

    @Test
    void listUserDevicesSkipsQueryWhenNoAuthorizedDevices() {
        GroupInfoServiceImpl service = spy(new GroupInfoServiceImpl());
        EquipmentCameraMapper mapper = mock(EquipmentCameraMapper.class);
        ReflectionTestUtils.setField(service, "equipmentCameraMapper", mapper);
        doReturn(Collections.emptyList()).when(service).getGroupsWithDevices(7L);

        assertTrue(service.listUserDevices(7L).isEmpty());
        verifyNoInteractions(mapper);
    }

    @Test
    void deviceListUsesAdminProjectionAndMappingAndRestrictsIds() throws Exception {
        Configuration config = new Configuration();
        config.setMapUnderscoreToCamelCase(true);
        String file = "mapper/EquipmentCameraMapper.xml";
        try (InputStream input = getClass().getClassLoader().getResourceAsStream(file)) {
            assertNotNull(input);
            new XMLMapperBuilder(input, config, file, config.getSqlFragments()).parse();
        }
        String namespace = EquipmentCameraMapper.class.getName() + ".";
        MappedStatement list = config.getMappedStatement(namespace + "listDeviceByIds");
        MappedStatement page = config.getMappedStatement(namespace + "pageDevice");
        Map<String, Object> params = new HashMap<>();
        params.put("deviceIds", Arrays.asList("101", "102"));
        String listSql = list.getBoundSql(params).getSql().replaceAll("\\s+", " ").trim();
        String pageSql = page.getBoundSql(Collections.emptyMap()).getSql().replaceAll("\\s+", " ").trim();
        assertEquals(pageSql.substring(0, pageSql.lastIndexOf(" WHERE ")),
                listSql.substring(0, listSql.lastIndexOf(" WHERE ")));
        assertEquals(page.getResultMaps().get(0).getId(), list.getResultMaps().get(0).getId());
        assertTrue(listSql.contains("WHERE ec.delete_status = 0 AND ec.id IN ( ? , ? )"));
        assertEquals(2, list.getBoundSql(params).getParameterMappings().size());
        for (Object ids : Arrays.asList(null, Collections.emptyList())) {
            params.put("deviceIds", ids);
            assertTrue(list.getBoundSql(params).getSql().contains("AND 1 = 0"));
        }
    }
}
