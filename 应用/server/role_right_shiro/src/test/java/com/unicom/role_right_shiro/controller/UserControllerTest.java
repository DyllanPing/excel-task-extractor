package com.unicom.role_right_shiro.controller;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.unicom.common.IConstants;
import com.unicom.role_right_shiro.dto.UserUpdateDTO;
import com.unicom.role_right_shiro.entity.UserEntity;
import com.unicom.role_right_shiro.service.UserService;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.utils.OssUtil;
import com.unicom.utils.ResponseResult;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.MockitoAnnotations;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mockStatic;

/**
 * @auth yangmao
 * @date 2024/8/22 16:48
 * @description
 */

@ExtendWith(MockitoExtension.class)
class UserControllerTest {
    @InjectMocks
    private UserController userController;

    @Mock
    private UserService userService;

    @Mock
    private OssUtil ossUtil;

    @BeforeEach
    public void setUp() {
        MockitoAnnotations.openMocks(this);
    }



    @Test
    void testUpdateNoPermission() {
        UserUpdateDTO userUpdateDTO = new UserUpdateDTO();
        userUpdateDTO.setId(123L);
        userUpdateDTO.setProfilePic("www.123.com");
        UserInfo userInfo = new UserInfo();
        userInfo.setId(1L);
        MockedStatic<SessionUserUtils> sessionUserUtils = mockStatic(SessionUserUtils.class);
        sessionUserUtils.when(SessionUserUtils::getUser).thenReturn(userInfo);
        ResponseResult<String> re = userController.update(userUpdateDTO);
        assertEquals(IConstants.NO_PERMISSION, re.getMessage());
        sessionUserUtils.close();
    }

    @Test
    void testUpdate() {
        UserUpdateDTO userUpdateDTO = new UserUpdateDTO();
        userUpdateDTO.setId(1L);
        userUpdateDTO.setProfilePic("www.123.com");
        UserInfo userInfo = new UserInfo();
        userInfo.setId(1L);
        MockedStatic<SessionUserUtils> sessionUserUtils = mockStatic(SessionUserUtils.class);
        sessionUserUtils.when(SessionUserUtils::getUser).thenReturn(userInfo);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), UserEntity.class);
        ResponseResult<String> re = userController.update(userUpdateDTO);
        assertEquals("修改成功", re.getData());
        sessionUserUtils.close();
    }

    @Test
    void testUploadProfilePicFail() {
        MultipartFile file = new MockMultipartFile("test.txt", "test.txt", "text/plain", "Hello, World".getBytes());
        ResponseResult<String> re = userController.uploadProfilePic(file);
        assertEquals("上传图像格式错误，请重新上传", re.getMessage());
    }
}