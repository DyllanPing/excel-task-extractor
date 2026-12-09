package com.unicom.video_server.service.impl;

import com.unicom.handler.ServiceException;
import com.unicom.role_right_shiro.entity.UserEntity;
import com.unicom.role_right_shiro.mapper.UserMapper;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.utils.AesEncryptUtil;
import com.unicom.video_server.component.VideoPlatformComponent;
import com.unicom.video_server.entity.*;
import com.unicom.video_server.mapper.*;
import com.unicom.video_server.utils.SessionRoleUtils;
import com.unicom.video_server.vo.*;
import okhttp3.*;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.*;
import org.mockito.MockedStatic;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.support.SimpleTransactionStatus;
import java.lang.reflect.Field;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class DeviceShareServiceTest {
    private static final String TOKEN = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopq";
    private final DeviceShareServiceImpl service = new DeviceShareServiceImpl();
    private final EquipmentCameraMapper cameras = mock(EquipmentCameraMapper.class);
    private final EnterpriseDeviceShareMapper shares = mock(EnterpriseDeviceShareMapper.class);
    private final UserMapper users = mock(UserMapper.class);
    private final EnterpriseMapper enterprises = mock(EnterpriseMapper.class);
    private final UserInspectionRoleMapper roles = mock(UserInspectionRoleMapper.class);
    private final ResourcePackageServiceImpl resources = mock(ResourcePackageServiceImpl.class);
    private final VideoPlatformComponent platform = mock(VideoPlatformComponent.class);
    private final TransactionTemplate transactions = mock(TransactionTemplate.class);
    private MockedStatic<SessionUserUtils> session;
    private MockedStatic<SessionRoleUtils> roleSession;
    private EquipmentCameraEntity camera;
    private EnterpriseDeviceShareEntity share;
    private EnterpriseEntity enterprise;
    private UserEntity owner;
    private UserInfo identity;

    @BeforeEach void setup() throws Exception {
        inject("baseMapper", shares); inject("cameraMapper", cameras); inject("userMapper", users);
        inject("enterpriseMapper", enterprises); inject("roleMapper", roles);
        inject("resourcePackageService", resources); inject("videoPlatformComponent", platform);
        inject("transactionTemplate", transactions);
        session = mockStatic(SessionUserUtils.class); roleSession = mockStatic(SessionRoleUtils.class);
        identity = new UserInfo(); identity.setId(7L);
        session.when(SessionUserUtils::getUser).thenReturn(identity);
        owner = account(7L); when(users.getById(7L)).thenReturn(owner);
        camera = new EquipmentCameraEntity(); camera.setId(11L); camera.setUserId(7L);
        camera.setName("P02-test"); camera.setDeleteStatus(false); camera.setOnline(1);
        camera.setAreaCode("430101"); camera.setDeviceId("D1"); camera.setChannelId("C1");
        camera.setShareStatus(1); camera.setShareToken(TOKEN);
        when(cameras.lockShareDevice(11L)).thenReturn(camera);
        when(cameras.findShareDevice(11L)).thenReturn(camera);
        share = new EnterpriseDeviceShareEntity(); share.setEquipmentId(11L); share.setViewNumber(5L);
        when(shares.findActive(11L)).thenReturn(share);
        enterprise = new EnterpriseEntity(); enterprise.setId(7L); enterprise.setDeleteStatus(0);
        enterprise.setStatus(1); enterprise.setName("P02-enterprise");
        when(shares.findOwnerEnterprise(7L)).thenReturn(enterprise);
        when(enterprises.selectById(7L)).thenReturn(enterprise);
        when(roles.selectList(any())).thenReturn(Collections.emptyList());
        when(transactions.execute(any())).thenAnswer(call ->
                ((TransactionCallback<?>) call.getArgument(0)).doInTransaction(new SimpleTransactionStatus()));
        when(shares.incrementViews(11L, TOKEN)).thenAnswer(call -> {
            share.setViewNumber(share.getViewNumber() + 1); return 1;
        });
    }

    @AfterEach void close() { roleSession.close(); session.close(); }

    @Test void repeatedGenerationReusesTokenWithoutResettingCounter() {
        DeviceShareVO result = service.generateQRCode(11L);
        assertEquals(Long.valueOf(11), result.getEquipmentId());
        assertEquals(TOKEN, result.getToken());
        verify(shares, never()).openShare(anyLong(), anyLong());
        verify(cameras, never()).updateShare(anyLong(), anyInt(), any());
        assertEquals(Long.valueOf(5), share.getViewNumber());
    }

    @Test void reopenUsesFreshRandomTokenAndRestoresSameCounter() {
        camera.setShareStatus(0); camera.setShareToken(null);
        when(shares.findActive(11L)).thenReturn(null);
        service.generateQRCode(11L);
        String nextToken = camera.getShareToken();
        assertTrue(nextToken.matches("[A-Za-z0-9_-]{43}")); assertNotEquals(TOKEN, nextToken);
        verify(cameras).updateShare(11L, 1, nextToken); verify(shares).openShare(11L, 7L);
        assertEquals(Long.valueOf(5), share.getViewNumber());
    }

    @Test void revokeIsDeviceScopedAndNeverRewritesCount() {
        service.cancelQRCode(11L); service.cancelQRCode(11L);
        verify(cameras, times(2)).updateShare(11L, 0, null);
        verify(shares, times(2)).closeShare(11L);
        verify(shares, never()).incrementViews(anyLong(), anyString());
        assertEquals(Long.valueOf(5), share.getViewNumber()); verifyNoInteractions(platform);
    }

    @Test void groupReadableOrOtherEnterpriseAccountCannotManage() {
        identity.setId(8L); when(users.getById(8L)).thenReturn(account(8L));
        assertThrows(ServiceException.class, () -> service.generateQRCode(11L));
        assertThrows(ServiceException.class, () -> service.deviceQRCode(11L));
        assertThrows(ServiceException.class, () -> service.cancelQRCode(11L));
        verify(cameras, never()).updateShare(anyLong(), anyInt(), any());
        verifyNoInteractions(platform);
    }

    @Test void managementUsesDatabaseIdentityAndBothDeviceAndOwnerRegion() {
        identity.setId(8L); UserEntity manager = account(8L); manager.setIsCityAccount(1);
        when(users.getById(8L)).thenReturn(manager);
        when(resources.currentResourceRegion()).thenReturn("4301");
        service.generateQRCode(11L);
        camera.setAreaCode("430201");
        assertThrows(ServiceException.class, () -> service.generateQRCode(11L));
        camera.setAreaCode("430101"); owner.setRegionId("430201");
        assertThrows(ServiceException.class, () -> service.cancelQRCode(11L));
        manager.setIsCityAccount(0); // 会话中的管理标记不能提升数据库普通账号。
        assertThrows(ServiceException.class, () -> service.generateQRCode(11L));
    }

    @Test void countyIsExactAndOnlyRealAdminIsUnrestricted() {
        identity.setId(8L); UserEntity manager = account(8L); manager.setIsCityAccount(2);
        when(users.getById(8L)).thenReturn(manager);
        when(resources.currentResourceRegion()).thenReturn("430101");
        service.generateQRCode(11L); camera.setAreaCode("430102");
        assertThrows(ServiceException.class, () -> service.generateQRCode(11L));
        manager.setUsername(AesEncryptUtil.aesEncrypt("admin"));
        service.generateQRCode(11L);
    }

    @Test void onlyLiveEnterpriseAdminRelationAuthorizesBranchDevice() {
        identity.setId(8L); when(users.getById(8L)).thenReturn(account(8L));
        UserInspectionRoleEntity role = new UserInspectionRoleEntity();
        role.setEnterpriseId(20L); role.setInspectionRole("admin");
        when(roles.selectList(any())).thenReturn(Collections.singletonList(role));
        EnterpriseEntity branchEnterprise = new EnterpriseEntity(); branchEnterprise.setStatus(1);
        when(enterprises.selectById(20L)).thenReturn(branchEnterprise);
        when(shares.countEnterpriseDevice(20L, 11L)).thenReturn(1);
        service.generateQRCode(11L);
        when(shares.countEnterpriseDevice(20L, 11L)).thenReturn(0);
        assertThrows(ServiceException.class, () -> service.generateQRCode(11L));
        when(shares.countEnterpriseDevice(20L, 11L)).thenReturn(1);
        role.setInspectionRole("inspector");
        assertThrows(ServiceException.class, () -> service.generateQRCode(11L));
        role.setInspectionRole("admin"); when(roles.selectList(any())).thenReturn(Arrays.asList(role, role));
        assertThrows(ServiceException.class, () -> service.generateQRCode(11L));
    }

    @Test void previewReturnsOnlyPlaybackFieldsAndCountsAfterSuccess() throws Exception {
        when(platform.play("D1", "C1")).thenReturn(play(0));
        DeviceSharePreviewVO result = service.previewQRCode(11L, TOKEN);
        assertEquals("https://example.test/live.m3u8", result.getPreviewUrl());
        assertEquals(Long.valueOf(6), result.getViewNumber());
        assertEquals("P02-enterprise", result.getEnterpriseName());
        verify(shares).incrementViews(11L, TOKEN);
    }

    @Test void selectedEnterpriseRoleMustStillExist() throws Exception {
        identity.setId(8L); when(users.getById(8L)).thenReturn(account(8L));
        java.lang.reflect.Constructor<SessionRoleUtils.RoleContext> constructor = SessionRoleUtils.RoleContext.class
                .getDeclaredConstructor(Long.class, String.class, Long.class);
        constructor.setAccessible(true);
        roleSession.when(SessionRoleUtils::getRoleContext).thenReturn(constructor.newInstance(7L, "admin", null));
        // 会话快照存在、真实角色已失效时，不能仅凭快照获得管理权限。
        assertThrows(ServiceException.class, () -> service.generateQRCode(11L));
        UserInspectionRoleEntity role = new UserInspectionRoleEntity(); role.setEnterpriseId(7L);
        role.setInspectionRole("admin"); when(roles.selectList(any())).thenReturn(Collections.singletonList(role));
        service.generateQRCode(11L);
    }

    @Test void changedOwnerAfterUpstreamCallCannotReturnOldStream() throws Exception {
        EquipmentCameraEntity transferred = new EquipmentCameraEntity(); transferred.setId(11L);
        transferred.setUserId(9L); transferred.setDeleteStatus(false); transferred.setShareStatus(1);
        transferred.setShareToken(TOKEN); transferred.setDeviceId("D1"); transferred.setChannelId("C1");
        when(users.getById(9L)).thenReturn(account(9L));
        when(cameras.lockShareDevice(11L)).thenReturn(transferred);
        when(platform.play("D1", "C1")).thenReturn(play(0));
        assertThrows(ServiceException.class, () -> service.previewQRCode(11L, TOKEN));
        verify(shares, never()).incrementViews(anyLong(), anyString());
    }

    @Test void conditionalCounterFailureNeverReturnsSuccessfulPreview() throws Exception {
        when(platform.play("D1", "C1")).thenReturn(play(0));
        when(shares.incrementViews(11L, TOKEN)).thenReturn(0);
        assertThrows(ServiceException.class, () -> service.previewQRCode(11L, TOKEN));
    }

    @Test void wrongCrossDeviceMissingAndCaseChangedTokensNeverReachPlatform() {
        for (String value : new String[]{null, "", "short", TOKEN.toLowerCase()}) {
            assertThrows(ServiceException.class, () -> service.previewQRCode(11L, value));
        }
        assertThrows(ServiceException.class, () -> service.previewQRCode(12L, TOKEN));
        assertThrows(ServiceException.class, () -> service.previewQRCode(-1L, TOKEN));
        verifyNoInteractions(platform); verify(shares, never()).incrementViews(anyLong(), anyString());
    }

    @Test void upstreamBusinessOrNetworkFailureDoesNotCount() throws Exception {
        when(platform.play("D1", "C1")).thenReturn(play(500));
        assertThrows(ServiceException.class, () -> service.previewQRCode(11L, TOKEN));
        when(platform.play("D1", "C1")).thenThrow(new java.io.IOException("failure"));
        assertThrows(ServiceException.class, () -> service.previewQRCode(11L, TOKEN));
        verify(shares, never()).incrementViews(anyLong(), anyString());
        verifyNoInteractions(transactions);
    }

    @Test void revokedDuringUpstreamCallCannotReturnStreamOrCount() throws Exception {
        when(platform.play("D1", "C1")).thenAnswer(call -> {
            camera.setShareStatus(0); camera.setShareToken(null); return play(0);
        });
        assertThrows(ServiceException.class, () -> service.previewQRCode(11L, TOKEN));
        verify(shares, never()).incrementViews(anyLong(), anyString());
    }

    @Test void invalidOwnerDeletedEnterpriseOrShareFailsBeforeUpstream() {
        owner.setDeleteStatus(true);
        assertThrows(ServiceException.class, () -> service.previewQRCode(11L, TOKEN));
        owner.setDeleteStatus(false); enterprise.setStatus(0);
        assertThrows(ServiceException.class, () -> service.previewQRCode(11L, TOKEN));
        enterprise.setStatus(1); enterprise.setDeleteStatus(1);
        assertThrows(ServiceException.class, () -> service.previewQRCode(11L, TOKEN));
        enterprise.setDeleteStatus(0); when(shares.findActive(11L)).thenReturn(null);
        assertThrows(ServiceException.class, () -> service.previewQRCode(11L, TOKEN));
        verifyNoInteractions(platform);
    }

    @Test void legacyQrReadDoesNotOpenOrCountAndRejectsRevoked() {
        DeviceShareVO result = service.deviceQRCode(11L);
        assertEquals(Long.valueOf(11), result.getEquipmentId());
        assertEquals(TOKEN, result.getToken());
        camera.setShareStatus(0);
        assertThrows(ServiceException.class, () -> service.deviceQRCode(11L));
        verify(cameras, never()).updateShare(anyLong(), anyInt(), any());
        verify(shares, never()).openShare(anyLong(), anyLong());
        verify(shares, never()).incrementViews(anyLong(), anyString());
    }

    @Test void tokenIsExcludedFromAllProjectJsonSerializers() throws Exception {
        for (String json : new String[]{new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(camera),
                com.alibaba.fastjson.JSON.toJSONString(camera), com.alibaba.fastjson2.JSON.toJSONString(camera)}) {
            assertFalse(json.contains(TOKEN)); assertFalse(json.contains("shareToken"));
        }
        assertFalse(EquipmentCameraEntity.class.getDeclaredField("shareToken")
                .getAnnotation(com.baomidou.mybatisplus.annotation.TableField.class).select());
        for (String name : new String[]{"shareStatus", "shareToken"}) {
            assertEquals(com.baomidou.mybatisplus.annotation.FieldStrategy.NEVER,
                    EquipmentCameraEntity.class.getDeclaredField(name)
                            .getAnnotation(com.baomidou.mybatisplus.annotation.TableField.class).updateStrategy());
        }
    }

    @Test void sqlPreservesCounterAndUsesConditionalAtomicIncrement() {
        Configuration configuration = new Configuration(); configuration.addMapper(EnterpriseDeviceShareMapper.class);
        Map<String, Object> args = new HashMap<>(); args.put("equipmentId", 11L); args.put("token", TOKEN); args.put("creator", 7L);
        String prefix = EnterpriseDeviceShareMapper.class.getName() + ".";
        String sql = configuration.getMappedStatement(prefix + "incrementViews").getBoundSql(args).getSql();
        assertTrue(sql.contains("view_number=s.view_number+1"));
        assertTrue(sql.contains("BINARY e.share_token=BINARY ?")); assertTrue(sql.contains("e.share_status=1"));
        String restore = configuration.getMappedStatement(prefix + "openShare").getBoundSql(args).getSql();
        assertFalse(restore.substring(restore.indexOf("ON DUPLICATE KEY UPDATE")).contains("view_number"));
        String branch = configuration.getMappedStatement(prefix + "countEnterpriseDevice").getBoundSql(args).getSql();
        assertTrue(branch.contains("s.delete_status=0")); assertTrue(branch.contains("r.delete_status=0"));
    }

    private UserEntity account(Long id) {
        UserEntity result = new UserEntity(); result.setId(id); result.setUsername("P02-test");
        result.setRegionId("430101"); result.setIsCityAccount(0); return result;
    }
    private Response play(int code) {
        return new Response.Builder().request(new Request.Builder().url("https://example.test").build())
                .protocol(Protocol.HTTP_1_1).code(200).message("OK")
                .body(ResponseBody.create(MediaType.parse("application/json"),
                        "{\"code\":" + code + ",\"data\":{\"https_hls\":\"https://example.test/live.m3u8\"}}"))
                .build();
    }
    private void inject(String name, Object value) throws Exception {
        Class<?> type = service.getClass();
        while (type != null) {
            try { Field field = type.getDeclaredField(name); field.setAccessible(true); field.set(service, value); return; }
            catch (NoSuchFieldException ignored) { type = type.getSuperclass(); }
        }
        throw new NoSuchFieldException(name);
    }
}
