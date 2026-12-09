package utils;

import com.unicom.handler.BaseExceptionHandler;
import com.unicom.utils.ResponseResult;
import org.junit.jupiter.api.Test;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import static org.junit.jupiter.api.Assertions.*;

class ResponseResultTest {
    @Test void authenticationResponseKeepsCodeAndMessage() {
        ResponseResult<Void> result = new ResponseResult<>(401, "登录已失效，请重新登录!");
        assertEquals(Integer.valueOf(401), result.getCode());
        assertEquals("登录已失效，请重新登录!", result.getMessage());
        assertTrue(result.getTimestamp() > 0);
        assertFalse(result.isSuccess());
        assertNull(result.getData());
    }

    @Test void invalidRequestsHaveActionableMessages() {
        BaseExceptionHandler handler = new BaseExceptionHandler();
        assertEquals("缺少请求参数：equipmentId", handler.exceptionHandler(
                new MissingServletRequestParameterException("equipmentId", "Long")).getMessage());
        assertEquals("请求参数格式错误：equipmentId", handler.exceptionHandler(
                new MethodArgumentTypeMismatchException("invalid", Long.class, "equipmentId", null, null)).getMessage());
        assertEquals("不支持该请求方式", handler.exceptionHandler(
                new HttpRequestMethodNotSupportedException("POST")).getMessage());
    }
}
