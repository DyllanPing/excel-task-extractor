package com.unicom.role_right_shiro.service.impl;

import com.alibaba.fastjson2.JSON;
import com.unicom.config.RSAConfig;
import com.unicom.role_right_shiro.mapper.UserMapper;
import com.unicom.role_right_shiro.vo.SecretVO;
import com.unicom.utils.RedisComponent;
import org.apache.shiro.SecurityUtils;
import org.apache.shiro.authc.UsernamePasswordToken;
import org.apache.shiro.session.Session;
import org.apache.shiro.subject.Subject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * @auth yangmao
 * @date 2024/8/23 9:34
 * @description
 */
@ExtendWith(MockitoExtension.class)
class LoginServiceImplTest {

    @InjectMocks
    private LoginServiceImpl loginServiceImpl;

    @Mock
    private RedisComponent redisUtil;

    @Mock
    private RSAConfig rsaConfig;

    @Mock
    private UserMapper userMapper;

//    @Test
//    void testLoginCaptcha() {
//        String username = "1808409999";
//        String password = "123456";
//        String memory = "LOGIN_ERROR_TIMES_" + username;
//
//        when(redisUtil.get(memory)).thenReturn(5);
//        when(redisUtil.getExpire(memory)).thenReturn(60L);
//        try {
//            loginServiceImpl.loginCaptcha(username, password);
//        } catch (ServiceException e) {
//            assertEquals("登录错误次数过多，请1分钟后重试", e.getMessage());
//        }
//
//        when(redisUtil.get(memory)).thenReturn(1);
//
//
//        MockedStatic<SecurityUtils> securityUtils = mockStatic(SecurityUtils.class);
//        Subject subject = mock(Subject.class);
//        Session session = mock(Session.class);
//        securityUtils.when(SecurityUtils::getSubject).thenReturn(subject);
//        when(subject.getSession()).thenReturn(session);
//        when(session.getId()).thenReturn("session");
//        when(rsaConfig.getPublicKey()).thenReturn("123");
//
//        String re = loginServiceImpl.loginCaptcha(username, password);
//        assertNull(re);
//        securityUtils.close();
//    }

    @Test
    void testGetToken() {
        UsernamePasswordToken token = new UsernamePasswordToken();
        MockedStatic<SecurityUtils> securityUtils = mockStatic(SecurityUtils.class);
        Subject subject = mock(Subject.class);
        Session session = mock(Session.class);
        securityUtils.when(SecurityUtils::getSubject).thenReturn(subject);
        when(subject.getSession()).thenReturn(session);
        when(session.getId()).thenReturn("session");
        when(rsaConfig.getPublicKey()).thenReturn("123");
        String tokenStr = loginServiceImpl.getToken(token);
        assertNull(tokenStr);
        securityUtils.close();
    }

    @Test
    void testGetHmacSecret_cacheHit_returnsCachedWithoutDb() {
        SecretVO cached = new SecretVO();
        cached.setAppId("id");
        cached.setAppKey("ak");
        cached.setAppSecret("sk");
        when(redisUtil.get("hmac_secret:ak")).thenReturn(JSON.toJSONString(cached));

        SecretVO result = loginServiceImpl.getHmacSecret("ak");

        assertEquals("sk", result.getAppSecret());
        verifyNoInteractions(userMapper);
    }

    @Test
    void testGetHmacSecret_cacheMiss_queriesDbAndCaches() {
        SecretVO dbSecret = new SecretVO();
        dbSecret.setAppSecret("sk");
        when(redisUtil.get("hmac_secret:ak")).thenReturn(null);
        when(userMapper.getHmacSecret("ak")).thenReturn(dbSecret);

        SecretVO result = loginServiceImpl.getHmacSecret("ak");

        assertSame(dbSecret, result);
        verify(redisUtil).set(eq("hmac_secret:ak"), anyString(), eq(1800L));
    }

    @Test
    void testGetHmacSecret_blankAppKey_returnsNullWithoutCalls() {
        assertNull(loginServiceImpl.getHmacSecret(" "));
        verifyNoInteractions(userMapper, redisUtil);
    }

}