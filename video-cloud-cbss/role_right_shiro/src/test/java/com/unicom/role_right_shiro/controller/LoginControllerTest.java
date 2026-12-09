package com.unicom.role_right_shiro.controller;

import com.unicom.common.CacheNames;
import com.unicom.common.IConstants;
import com.unicom.role_right_shiro.dto.LoginCaptchaDTO;
import com.unicom.role_right_shiro.dto.LoginPhoneDTO;
import com.unicom.role_right_shiro.dto.UserUpdatePasswordDTO;
import com.unicom.role_right_shiro.entity.UserEntity;
import com.unicom.role_right_shiro.service.LoginService;
import com.unicom.role_right_shiro.service.LoginAuditLogService;
import com.unicom.role_right_shiro.service.UserService;
import com.unicom.role_right_shiro.vo.CaptchaVO;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.utils.AesEncryptUtil;
import com.unicom.utils.MessageUtils;
import com.unicom.utils.RedisComponent;
import com.unicom.utils.ResponseResult;
import org.apache.shiro.SecurityUtils;
import org.apache.shiro.subject.Subject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

/**
 * 功能描述:
 *
 * @author Lil_Seven
 * @version [视频云标准产品v1.1]
 */

@ExtendWith(MockitoExtension.class)
class LoginControllerTest {

    @InjectMocks
    private LoginController loginController;

    @Mock
    private LoginService loginService;

    @Mock
    private LoginAuditLogService loginAuditLogService;

    @Mock
    private UserService userService;

    @Mock
    private MessageUtils messageUtils;

    @Mock
    private RedisComponent redisUtil;

    @Test
    void testLoginNullParam() {
        LoginCaptchaDTO loginDTO = null;
        ResponseResult<String> response = loginController.login(loginDTO);
        assertEquals(IConstants.NULL_PARAM, response.getMessage());

        loginDTO = new LoginCaptchaDTO();
        loginDTO.setUsername("test");
        response = loginController.login(loginDTO);
        assertEquals(IConstants.NULL_PARAM, response.getMessage());

        loginDTO.setPassword("test");
        response = loginController.login(loginDTO);
        assertEquals(IConstants.NULL_PARAM, response.getMessage());

        loginDTO.setKey("test");
        response = loginController.login(loginDTO);
        assertEquals(IConstants.NULL_PARAM, response.getMessage());

        loginDTO.setCaptcha("test");
        response = loginController.login(loginDTO);
        assertEquals("success", response.getMessage());
    }

    @Test
    void testLoginSuccess() {
        LoginCaptchaDTO loginDTO = new LoginCaptchaDTO("test", "test", "test", "test");
        when(loginService.loginCaptcha(nullable(String.class), nullable(String.class), any())).thenReturn("success");
        ResponseResult<String> response = loginController.login(loginDTO);
        assertEquals("success", response.getData());
        verify(loginService).loginCaptcha(nullable(String.class), nullable(String.class), any());
    }

    @Test
    void testCaptcha() {
        ResponseResult<CaptchaVO> response = loginController.captcha();
        assertEquals("success", response.getMessage());
    }

    @Test
    void testGetLoginMessageCodeError() {
        String phoneNumber = AesEncryptUtil.aesEncrypt("18608409999");
        UserEntity userEntity = null;
        when(userService.getByUsername(any())).thenReturn(userEntity);
        ResponseResult<String> response = loginController.getLoginMessageCode(phoneNumber);
        assertEquals(IConstants.SEND_MESSAGE_ERROR, response.getMessage());
    }

    @Test
    void testGetLoginMessageCodeSuccess() {
        String phoneNumber = AesEncryptUtil.aesEncrypt("18608409999");
        UserEntity userEntity = new UserEntity();
        when(userService.getByUsername(any())).thenReturn(userEntity);
        ResponseResult<String> response = loginController.getLoginMessageCode(phoneNumber);
        assertEquals("短信发送失败", response.getMessage());
    }

    @Test
    void testLoginByPhoneError() {
        LoginPhoneDTO userDTO = new LoginPhoneDTO();
        userDTO.setCode("123456");
        userDTO.setUsername(AesEncryptUtil.aesEncrypt("18608409999"));
        when(redisUtil.get(anyString())).thenReturn(null);
        ResponseResult<String> response = loginController.loginByPhone(userDTO);
        assertEquals("验证码错误", response.getMessage());
        verify(loginService, never()).loginByPhone(anyString(), any());
    }

    @Test
    void testLoginByPhoneSuccess() {
        LoginPhoneDTO userDTO = new LoginPhoneDTO();
        userDTO.setCode("123456");
        userDTO.setUsername(AesEncryptUtil.aesEncrypt("18608409999"));
        when(redisUtil.get(anyString())).thenReturn("123456");
        ResponseResult<String> response = loginController.loginByPhone(userDTO);
        assertEquals("success", response.getMessage());
    }

    @Test
    void testGetUserInfo() {
        UserInfo userInfo = new UserInfo();
        when(loginService.getInfo()).thenReturn(userInfo);
        ResponseResult<UserInfo> response = loginController.getUserInfo();
        assertEquals(userInfo, response.getData());
    }

    @Test
    void testLogout() {
        // 创建SecurityUtils的模拟对象
        MockedStatic<SecurityUtils> securityUtils = mockStatic(SecurityUtils.class);
        Subject subject = mock(Subject.class);
        securityUtils.when(SecurityUtils::getSubject).thenReturn(subject);
        when(subject.isAuthenticated()).thenReturn(false);
        ResponseResult<String> response = loginController.logout();
        verify(subject).logout();
        assertEquals("success", response.getMessage());
        securityUtils.close();
    }

    @Test
    void testLogoutAuditsAuthenticatedUser() {
        MockedStatic<SecurityUtils> securityUtils = mockStatic(SecurityUtils.class);
        Subject subject = mock(Subject.class);
        org.apache.shiro.session.Session session = mock(org.apache.shiro.session.Session.class);
        UserInfo user = new UserInfo();
        user.setId(7L);
        securityUtils.when(SecurityUtils::getSubject).thenReturn(subject);
        when(subject.isAuthenticated()).thenReturn(true);
        when(subject.getSession()).thenReturn(session);
        when(session.getAttribute(IConstants.SESSION_USER_INFO)).thenReturn(user);
        loginController.logout();
        verify(loginAuditLogService).record(eq(7L), eq("logout"), any(), any());
        securityUtils.close();
    }

    @Test
    void testGetUpdateMessageCodeError() {
        String phoneNumber = AesEncryptUtil.aesEncrypt("18608409999");
        UserEntity userEntity = null;
        when(userService.getByUsername(any())).thenReturn(userEntity);
        ResponseResult<String> response = loginController.getUpdateMessageCode(phoneNumber);
        assertEquals(IConstants.SEND_MESSAGE_ERROR, response.getMessage());
    }

    @Test
    void testGetUpdateMessageCodeSuccess() {
        String phoneNumber = AesEncryptUtil.aesEncrypt("18608409999");
        UserEntity userEntity = new UserEntity();
        when(userService.getByUsername(any())).thenReturn(userEntity);

        ResponseResult<String> response = loginController.getUpdateMessageCode(phoneNumber);
        assertEquals("短信发送失败", response.getMessage());
    }

    @Test
    void testUpdatePasswordWeakPassword() {
        UserUpdatePasswordDTO userUpdatePasswordDTO = new UserUpdatePasswordDTO();
        userUpdatePasswordDTO.setPassword(AesEncryptUtil.aesEncrypt("123456"));
        userUpdatePasswordDTO.setUsername(AesEncryptUtil.aesEncrypt("18608409999"));
        ResponseResult<String> response = loginController.updatePassword(userUpdatePasswordDTO);
        assertEquals("弱密码", response.getMessage());
    }

    @Test
    void testUpdatePasswordError() {
        UserUpdatePasswordDTO userUpdatePasswordDTO = new UserUpdatePasswordDTO();
        userUpdatePasswordDTO.setPassword(AesEncryptUtil.aesEncrypt("qwe123QWE!@#"));
        userUpdatePasswordDTO.setUsername(AesEncryptUtil.aesEncrypt("18608409999"));
        userUpdatePasswordDTO.setCode("123456");
        when(redisUtil.get(anyString())).thenReturn("");
        ResponseResult<String> response = loginController.updatePassword(userUpdatePasswordDTO);
        assertEquals("验证码错误", response.getMessage());
    }

    @Test
    void testUpdatePasswordSuccess() {
        UserUpdatePasswordDTO userUpdatePasswordDTO = new UserUpdatePasswordDTO();
        userUpdatePasswordDTO.setPassword(AesEncryptUtil.aesEncrypt("qwe123QWE!@#"));
        userUpdatePasswordDTO.setUsername(AesEncryptUtil.aesEncrypt("18608409999"));
        userUpdatePasswordDTO.setCode("123456");
        when(redisUtil.get(anyString())).thenReturn("123456");
        ResponseResult<String> response = loginController.updatePassword(userUpdatePasswordDTO);
        assertEquals("修改成功", response.getData());
    }

    @Test
    void testGetAppUrl() {
        when(loginService.getAppUrl()).thenReturn("www.test.com");
        ResponseResult<String> response = loginController.getAppUrl();
        assertEquals("www.test.com", response.getData());
    }
}
