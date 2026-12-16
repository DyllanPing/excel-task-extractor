package com.unicom.role_right_shiro.shiro;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import org.apache.shiro.authz.UnauthenticatedException;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import javax.servlet.ServletOutputStream;
import javax.servlet.ServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;

class CustomerTokenFilterTest {
    @Test void anonymousResponseUsesUtf8AndKeepsAuthenticationCode() throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ServletOutputStream output = mock(ServletOutputStream.class);
        doAnswer(call -> { bytes.write((byte[]) call.getArgument(0)); return null; })
                .when(output).write(any(byte[].class));
        HttpServletResponse response = mock(HttpServletResponse.class);
        when(response.getOutputStream()).thenReturn(output);
        try (MockedStatic<SessionUserUtils> session = mockStatic(SessionUserUtils.class)) {
            session.when(SessionUserUtils::getUser).thenThrow(new UnauthenticatedException());
            CustomerTokenFilter filter = new CustomerTokenFilter("local", 60, null, false, "");
            assertFalse(filter.onAccessDenied(mock(ServletRequest.class), response));
        }
        JSONObject result = JSON.parseObject(new String(bytes.toByteArray(), StandardCharsets.UTF_8));
        assertEquals(401, result.getIntValue("code"));
        assertEquals("登录已失效，请重新登录!", result.getString("message"));
        verify(response).setContentType("application/json; charset=utf-8");
    }
}
