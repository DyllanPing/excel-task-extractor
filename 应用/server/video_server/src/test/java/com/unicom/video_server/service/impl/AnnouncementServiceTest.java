package com.unicom.video_server.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.MybatisSqlSessionFactoryBuilder;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.unicom.config.RSAConfig;
import com.unicom.handler.ServiceException;
import com.unicom.role_right_shiro.entity.UserEntity;
import com.unicom.role_right_shiro.mapper.UserMapper;
import com.unicom.role_right_shiro.shiro.ShiroConfig;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.utils.AesEncryptUtil;
import com.unicom.video_server.dto.*;
import com.unicom.video_server.entity.AnnouncementEntity;
import com.unicom.video_server.mapper.AnnouncementMapper;
import com.unicom.video_server.vo.*;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.shiro.authz.UnauthenticatedException;
import org.apache.shiro.mgt.SessionsSecurityManager;
import org.junit.jupiter.api.*;
import org.mockito.MockedStatic;
import org.springframework.dao.DuplicateKeyException;
import javax.validation.Validation;
import javax.validation.ValidatorFactory;
import java.lang.reflect.Field;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AnnouncementServiceTest {
    private AnnouncementServiceImpl service;
    private AnnouncementMapper mapper;
    private UserMapper users;
    private UserInfo sessionUser;
    private UserEntity account;
    private MockedStatic<SessionUserUtils> session;

    @BeforeEach void setup() throws Exception {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), "test"), AnnouncementEntity.class);
        service = new AnnouncementServiceImpl();
        mapper = mock(AnnouncementMapper.class);
        users = mock(UserMapper.class);
        inject(service, "baseMapper", mapper);
        inject(service, "userMapper", users);
        session = mockStatic(SessionUserUtils.class);
        sessionUser = new UserInfo();
        sessionUser.setId(7L);
        session.when(SessionUserUtils::getUser).thenAnswer(c -> sessionUser);
        account = new UserEntity();
        account.setId(7L);
        account.setUsername(AesEncryptUtil.aesEncrypt("admin"));
        when(users.getById(anyLong())).thenAnswer(c -> { account.setId(c.getArgument(0)); return account; });
        when(mapper.getCarousel()).thenReturn(false);
    }

    @AfterEach void close() { session.close(); }

    @Test void draftSaveAndPublishFreezeContentAndAreIdempotent() {
        AnnouncementSaveDTO dto = validDTO();
        when(mapper.insert(any())).thenAnswer(c -> { ((AnnouncementEntity)c.getArgument(0)).setId(10L); return 1; });
        assertEquals(Long.valueOf(10), service.saveAnnouncement(dto));
        AnnouncementEntity row = row("draft");
        when(mapper.lockById(10L)).thenReturn(row);
        when(mapper.updateById(any())).thenReturn(1);
        dto.setId(10L);
        dto.setSummary("edited draft");
        service.saveAnnouncement(dto);
        assertEquals("edited draft", row.getSummary());
        service.publish(10L);
        service.publish(10L);
        assertEquals("published", row.getPublishStatus());
        verify(mapper, times(2)).updateById(row);
        assertThrows(ServiceException.class, () -> service.saveAnnouncement(dto));
    }

    @Test void ordinaryCityDeletedAndMissingAccountsCannotManage() {
        for (int city : new int[]{0, 1, 2}) {
            account.setUsername("ordinary"); account.setIsCityAccount(city);
            // Even a forged session admin name cannot promote the real account.
            sessionUser.setUsername(AesEncryptUtil.aesEncrypt("admin"));
            rejectManagement();
        }
        account.setUsername(AesEncryptUtil.aesEncrypt("admin"));
        account.setDeleteStatus(true);
        rejectManagement();
        rejectReading();
        when(users.getById(anyLong())).thenReturn(null);
        rejectManagement();
        rejectReading();
        verifyNoInteractions(mapper);
    }

    private void rejectManagement() {
        assertThrows(ServiceException.class, () -> service.saveAnnouncement(validDTO()));
        assertThrows(ServiceException.class, () -> service.publish(10L));
        assertThrows(ServiceException.class, () -> service.setCarousel(true));
    }

    private void rejectReading() {
        assertThrows(ServiceException.class, () -> service.pageAnnouncements(1, 10));
        assertThrows(ServiceException.class, () -> service.getAnnouncement(10L));
    }

    @Test void anonymousPreviewHasOnlyPublicFieldsAndTimeAndPublicationFilters() throws Exception {
        session.when(SessionUserUtils::getUser).thenThrow(new UnauthenticatedException());
        AnnouncementEntity row = row("published");
        row.setContent("private body"); row.setCreateUser(7L);
        when(mapper.selectOne(any())).thenAnswer(c -> {
            LambdaQueryWrapper<AnnouncementEntity> query = c.getArgument(0);
            String sql = query.getSqlSegment();
            assertTrue(sql.contains("publish_status ="));
            assertTrue(sql.contains("public_preview_enabled ="));
            assertTrue(sql.contains("preview_start_time <="));
            assertTrue(sql.contains("release_date DESC,id DESC"));
            assertTrue(sql.endsWith("LIMIT 1"));
            assertFalse(query.getSqlSelect().contains("content"));
            assertFalse(query.getSqlSelect().contains("create_user"));
            assertTrue(query.getParamNameValuePairs().containsValue("published"));
            assertTrue(query.getParamNameValuePairs().containsValue(true));
            return row;
        });
        AnnouncementPreviewVO vo = service.publicPreview();
        Set<String> fields = new HashSet<>();
        new ObjectMapper().valueToTree(vo).fieldNames().forEachRemaining(fields::add);
        assertEquals(new HashSet<>(Arrays.asList("version", "summary", "releaseDate", "previewStartTime")), fields);
        verifyNoInteractions(users);
        assertThrows(UnauthenticatedException.class, service::current);
        assertThrows(UnauthenticatedException.class, () -> service.confirm("TEST-P10-1"));
        assertThrows(UnauthenticatedException.class, () -> service.pageAnnouncements(1, 10));
        assertThrows(UnauthenticatedException.class, () -> service.getAnnouncement(10L));
    }

    @Test void confirmationIsPerUserPerVersionAndNewVersionIsUnconfirmed() {
        account.setUsername("ordinary");
        AnnouncementEntity published = row("published");
        when(mapper.selectOne(any())).thenReturn(published);
        Set<String> confirmations = new HashSet<>();
        when(mapper.confirm(anyLong(), anyString())).thenAnswer(c -> confirmations.add(c.getArgument(0) + ":" + c.getArgument(1)) ? 1 : 0);
        when(mapper.countConfirmation(anyLong(), anyString())).thenAnswer(c -> confirmations.contains(c.getArgument(0) + ":" + c.getArgument(1)) ? 1 : 0);
        assertFalse(service.current().getConfirmed()); // Later: read only, no write.
        verify(mapper, never()).confirm(anyLong(), anyString());
        service.confirm("TEST-P10-1"); service.confirm("TEST-P10-1");
        assertTrue(service.current().getConfirmed());
        sessionUser.setId(8L);
        assertFalse(service.current().getConfirmed());
        service.confirm("TEST-P10-1");
        assertEquals(2, confirmations.size());
        published.setVersion("TEST-P10-2");
        assertFalse(service.current().getConfirmed());
        sessionUser.setId(7L);
        assertFalse(service.current().getConfirmed());
    }

    @Test void currentUsesLatestDateThenIdWithoutPreviewTimeFilter() {
        when(mapper.selectOne(any())).thenAnswer(c -> {
            LambdaQueryWrapper<AnnouncementEntity> query = c.getArgument(0);
            String sql = query.getSqlSegment();
            assertTrue(sql.contains("release_date DESC,id DESC"));
            assertFalse(sql.contains("preview_start_time"));
            return row("published");
        });
        assertFalse(service.current().getCarouselEnabled());
        when(mapper.getCarousel()).thenReturn(true);
        assertTrue(service.current().getCarouselEnabled());
    }

    @Test void globalSwitchIsIndependentOfPublishingAndMissingConfigFails() {
        when(mapper.setCarousel(true, 7L)).thenReturn(1);
        service.setCarousel(true);
        when(mapper.lockById(10L)).thenReturn(row("draft"));
        when(mapper.updateById(any())).thenReturn(1);
        service.publish(10L);
        verify(mapper, times(1)).setCarousel(anyBoolean(), anyLong());
        assertThrows(ServiceException.class, () -> service.setCarousel(false));
        assertThrows(ServiceException.class, () -> service.setCarousel(null));
        when(mapper.selectOne(any())).thenReturn(row("published"));
        when(mapper.getCarousel()).thenReturn(null);
        assertThrows(ServiceException.class, service::current);
    }

    @Test void missingDraftUnknownVersionAndWriteFailuresAreRejected() {
        when(mapper.selectOne(any())).thenReturn(null);
        assertNull(service.current()); assertNull(service.publicPreview());
        assertThrows(ServiceException.class, () -> service.confirm("draft-or-unknown"));
        assertThrows(ServiceException.class, () -> service.confirm(" "));
        assertThrows(ServiceException.class, () -> service.publish(10L));
        verify(mapper, never()).confirm(anyLong(), anyString());
        when(mapper.insert(any())).thenThrow(new DuplicateKeyException("duplicate"));
        assertEquals("公告版本已存在", assertThrows(ServiceException.class, () -> service.saveAnnouncement(validDTO())).getMessage());
        when(mapper.lockById(10L)).thenReturn(row("invalid"));
        assertThrows(ServiceException.class, () -> service.publish(10L));
        when(mapper.lockById(10L)).thenReturn(row("draft"));
        assertThrows(ServiceException.class, () -> service.publish(10L));
    }

    @Test void pageIsBoundedOrderedAndOmitsBody() {
        when(mapper.selectPage(any(), any())).thenAnswer(c -> {
            LambdaQueryWrapper<AnnouncementEntity> query = c.getArgument(1);
            assertFalse(query.getSqlSelect().contains("content"));
            assertTrue(query.getSqlSegment().contains("release_date DESC,id DESC"));
            assertFalse(query.getSqlSegment().contains("publish_status ="));
            Page<AnnouncementEntity> page = c.getArgument(0);
            page.setRecords(Collections.singletonList(row("draft")));
            page.setTotal(1);
            return page;
        });
        IPage<AnnouncementVO> result = service.pageAnnouncements(1, 100);
        assertEquals(1, result.getRecords().size());
        for (int[] params : new int[][]{{0, 10}, {1, 0}, {1, 101}}) {
            assertThrows(ServiceException.class, () -> service.pageAnnouncements(params[0], params[1]));
        }
        when(mapper.selectById(10L)).thenReturn(row("draft"));
        assertEquals("draft", service.getAnnouncement(10L).getPublishStatus());
        assertThrows(ServiceException.class, () -> service.getAnnouncement(11L));
    }

    @Test void ordinaryAndCityCanReadPublishedHistoryButCannotReadDrafts() {
        when(mapper.selectPage(any(), any())).thenAnswer(c -> {
            LambdaQueryWrapper<AnnouncementEntity> query = c.getArgument(1);
            assertTrue(query.getSqlSegment().contains("publish_status ="));
            assertTrue(query.getParamNameValuePairs().containsValue("published"));
            assertTrue(query.getSqlSegment().contains("release_date DESC,id DESC"));
            assertFalse(query.getSqlSelect().contains("content"));
            Page<AnnouncementEntity> page = c.getArgument(0);
            page.setRecords(Collections.singletonList(row("published")));
            page.setTotal(1);
            return page;
        });
        when(mapper.selectById(10L)).thenReturn(row("published"));
        when(mapper.selectById(11L)).thenReturn(row("draft"));
        for (int city : new int[]{0, 1, 2}) {
            account.setUsername("ordinary"); account.setIsCityAccount(city);
            sessionUser.setUsername(AesEncryptUtil.aesEncrypt("admin"));
            IPage<AnnouncementVO> page = service.pageAnnouncements(1, 10);
            assertEquals("published", page.getRecords().get(0).getPublishStatus());
            assertEquals("published", service.getAnnouncement(10L).getPublishStatus());
            assertEquals("公告不存在", assertThrows(ServiceException.class, () -> service.getAnnouncement(11L)).getMessage());
            assertEquals("公告不存在", assertThrows(ServiceException.class, () -> service.getAnnouncement(12L)).getMessage());
            assertThrows(ServiceException.class, () -> service.pageAnnouncements(1, 101));
        }
    }

    @Test void beanValidationCoversRequiredFieldsAndBoundaries() throws Exception {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            assertTrue(factory.getValidator().validate(validDTO()).isEmpty());
            assertFalse(factory.getValidator().validate(new AnnouncementSaveDTO()).isEmpty());
            AnnouncementSaveDTO dto = validDTO();
            dto.setVersion(String.join("", Collections.nCopies(51, "x")));
            assertFalse(factory.getValidator().validate(dto).isEmpty());
            dto = validDTO(); dto.setContent(String.join("", Collections.nCopies(20001, "x")));
            assertFalse(factory.getValidator().validate(dto).isEmpty());
            assertFalse(factory.getValidator().validate(new AnnouncementPublishDTO()).isEmpty());
            assertFalse(factory.getValidator().validate(new AnnouncementCarouselDTO()).isEmpty());
            assertFalse(factory.getValidator().validate(new AnnouncementConfirmDTO()).isEmpty());
        }
        AnnouncementConfirmDTO dto = new ObjectMapper().configure(com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
                .readValue("{\"version\":\"TEST-P10-1\",\"userId\":8}", AnnouncementConfirmDTO.class);
        assertEquals("TEST-P10-1", dto.getVersion());
        assertThrows(NoSuchFieldException.class, () -> AnnouncementConfirmDTO.class.getDeclaredField("userId"));
    }

    @Test void sqlUsesUniqueKeyUpsertAndPublishedVersionFilter() {
        MybatisConfiguration config = new MybatisConfiguration();
        config.addMapper(AnnouncementMapper.class);
        new MybatisSqlSessionFactoryBuilder().build(config);
        Map<String, Object> params = new HashMap<>(); params.put("userId", 7L); params.put("version", "TEST-P10-1");
        BoundSql bound = config.getMappedStatement(AnnouncementMapper.class.getName() + ".confirm").getBoundSql(params);
        assertTrue(bound.getSql().contains("ON DUPLICATE KEY UPDATE user_id=user_id"));
        assertEquals(2, bound.getParameterMappings().size());
        assertFalse(bound.getSql().contains("TEST-P10-1"));
    }

    @Test void shiroOnlyAddsExactAnonymousPreviewPath() throws Exception {
        ShiroConfig config = new ShiroConfig();
        inject(config, "rsaConfig", mock(RSAConfig.class));
        Map<String, String> rules = config.factory(mock(SessionsSecurityManager.class)).getFilterChainDefinitionMap();
        assertEquals("anon", rules.get("/announcement/publicPreview"));
        assertEquals("token", rules.get("/**"));
        assertEquals(1, rules.keySet().stream().filter(k -> k.startsWith("/announcement")).count());
        assertEquals("anon", rules.get("/login/**"));
    }

    private AnnouncementSaveDTO validDTO() {
        AnnouncementSaveDTO dto = new AnnouncementSaveDTO();
        dto.setVersion("TEST-P10-1"); dto.setReleaseDate(new Date()); dto.setSummary("summary");
        dto.setContent("body"); dto.setPublicPreviewEnabled(true); dto.setPreviewStartTime(new Date());
        return dto;
    }

    private AnnouncementEntity row(String status) {
        AnnouncementEntity row = new AnnouncementEntity(); row.setId(10L); row.setVersion("TEST-P10-1");
        row.setPublishStatus(status); row.setReleaseDate(new Date()); row.setSummary("summary");
        row.setPublicPreviewEnabled(true); row.setPreviewStartTime(new Date()); return row;
    }

    private static void inject(Object target, String name, Object value) throws Exception {
        Class<?> type = target.getClass();
        while (type != null) {
            try { Field field = type.getDeclaredField(name); field.setAccessible(true); field.set(target, value); return; }
            catch (NoSuchFieldException ex) { type = type.getSuperclass(); }
        }
        throw new NoSuchFieldException(name);
    }
}
