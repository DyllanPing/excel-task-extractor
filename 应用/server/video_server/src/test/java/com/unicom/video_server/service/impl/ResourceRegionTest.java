package com.unicom.video_server.service.impl;

import com.unicom.handler.ServiceException;
import com.unicom.role_right_shiro.entity.RegionEntity;
import com.unicom.role_right_shiro.entity.UserEntity;
import com.unicom.role_right_shiro.mapper.UserMapper;
import com.unicom.role_right_shiro.service.RegionService;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.utils.AesEncryptUtil;
import com.unicom.video_server.mapper.ResourcePackageMapper;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.*;
import org.mockito.MockedStatic;

import java.io.InputStream;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ResourceRegionTest {
    private final ResourcePackageServiceImpl service = new ResourcePackageServiceImpl();
    private final UserMapper users = mock(UserMapper.class);
    private final RegionService regions = mock(RegionService.class);
    private final ResourcePackageMapper resources = mock(ResourcePackageMapper.class);
    private UserEntity account;
    private MockedStatic<SessionUserUtils> session;

    @BeforeEach void setup() throws Exception {
        inject("userMapper", users);
        inject("regionService", regions);
        inject("resourcePackageMapper", resources);
        session = mockStatic(SessionUserUtils.class);
        UserInfo snapshot = new UserInfo();
        snapshot.setId(7L);
        snapshot.setIsCityAccount(2);
        snapshot.setRegionId("999999");
        session.when(SessionUserUtils::getUser).thenReturn(snapshot);
        account = new UserEntity();
        account.setId(7L);
        account.setUsername("test-account");
        account.setIsCityAccount(1);
        account.setRegionId("430100");
        when(users.getById(7L)).thenReturn(account);
        when(regions.normalizeRegionIdForTreeLookup(anyString())).thenAnswer(call -> {
            String id = call.getArgument(0);
            return id.length() == 6 && id.endsWith("00") ? id.substring(0, 4) : id;
        });
        when(regions.getById(anyString())).thenReturn(new RegionEntity());
    }

    @AfterEach void close() { session.close(); }

    @Test void cityAndCountyUseDatabaseScopeInBothQueries() {
        for (String id : new String[]{"430100", "4301", "430101"}) {
            account.setRegionId(id);
            queryBoth();
            verifyScope(id.equals("430100") ? "4301" : id);
            clearInvocations(resources);
        }
        account.setIsCityAccount(2);
        queryBoth();
        verifyScope("430101");
    }

    @Test void onlyRealSuperAdminHasUnrestrictedScope() {
        account.setUsername(AesEncryptUtil.aesEncrypt("admin"));
        account.setIsCityAccount(0);
        account.setRegionId(null);
        queryBoth();
        verifyScope(null);
    }

    @Test void productOptionsRequireTrustedManagementAccount() {
        service.getProductTypeOptions();
        verify(resources).getProductTypeOptions();
        clearInvocations(resources);
        account.setIsCityAccount(0);
        assertThrows(ServiceException.class, () -> service.getProductTypeOptions());
        verifyNoInteractions(resources);
    }

    @Test void rejectsInvalidMissingOrDeletedRegionBeforeQuery() {
        for (String id : new String[]{null, "", "43", "abc100", "430000"}) {
            account.setRegionId(id);
            rejectBoth();
        }
        account.setRegionId("430101");
        when(regions.getById("430101")).thenReturn(null);
        rejectBoth();
        RegionEntity deleted = new RegionEntity();
        deleted.setDeleteStatus(true);
        when(regions.getById("430101")).thenReturn(deleted);
        rejectBoth();
        verifyNoInteractions(resources);
    }

    @Test void sessionManagementFlagCannotPromoteOrdinaryOrDeletedAccount() {
        account.setIsCityAccount(0);
        rejectBoth();
        account.setIsCityAccount(1);
        account.setDeleteStatus(true);
        rejectBoth();
        when(users.getById(7L)).thenReturn(null);
        rejectBoth();
        verifyNoInteractions(resources);
    }

    @Test void bothSqlStatementsKeepScopeAlongsideClientFilters() throws Exception {
        Configuration config = new Configuration();
        String file = "mapper/ResourcePackageMapper.xml";
        try (InputStream input = getClass().getClassLoader().getResourceAsStream(file)) {
            assertNotNull(input);
            new XMLMapperBuilder(input, config, file, config.getSqlFragments()).parse();
        }
        String optionsSql = config.getMappedStatement(ResourcePackageMapper.class.getName() + ".getProductTypeOptions")
                .getBoundSql(new HashMap<>()).getSql();
        assertTrue(optionsSql.contains("product.delete_status = 0 AND product.id >= 0"));
        assertFalse(optionsSql.contains("resource_package rp"));
        for (String method : new String[]{"pageAlgorithm", "getAlgorithmData"}) {
            for (String region : new String[]{null, "4301", "430101"}) {
                Map<String, Object> params = new HashMap<>();
                params.put("authorizedRegionId", region);
                params.put("resourceId", "foreign-resource");
                String sql = config.getMappedStatement(ResourcePackageMapper.class.getName() + "." + method)
                        .getBoundSql(params).getSql().replaceAll("\\s+", " ");
                assertTrue(sql.contains("CAST(rp.id AS CHAR) like"));
                assertEquals("4301".equals(region), sql.contains("su.region_id like concat"));
                assertEquals("430101".equals(region), sql.contains("su.region_id ="));
            }
        }
    }

    private void queryBoth() {
        service.pageAlgorithm(1, 10, null, null, null, null, null, "foreign-resource", null, null);
        service.getAlgorithmData(null, null, null, null, null, "foreign-resource");
    }

    private void rejectBoth() {
        assertThrows(ServiceException.class, () -> service.pageAlgorithm(1, 10, null, null, null, null, null, null, null, null));
        assertThrows(ServiceException.class, () -> service.getAlgorithmData(null, null, null, null, null, null));
    }

    private void verifyScope(String region) {
        verify(resources).pageAlgorithm(any(), isNull(), isNull(), isNull(), isNull(), eq(AesEncryptUtil.KEY),
                isNull(), eq("foreign-resource"), isNull(), isNull(), eq(region));
        verify(resources).getAlgorithmData(isNull(), isNull(), isNull(), isNull(), isNull(), eq("foreign-resource"),
                eq(AesEncryptUtil.KEY), eq(region));
    }

    private void inject(String name, Object value) throws Exception {
        Field field = ResourcePackageServiceImpl.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(service, value);
    }
}
