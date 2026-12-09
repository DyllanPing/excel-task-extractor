package com.unicom.handler;

import com.unicom.utils.ResponseResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@ControllerAdvice
@Slf4j
public class BaseExceptionHandler {

    @ExceptionHandler(value = Exception.class)
    @ResponseBody
    public ResponseResult<String> exceptionHandler(Exception e) {
        log.error(e.getMessage(), e);
        if (e instanceof MissingServletRequestParameterException) {
            return ResponseResult.error("缺少请求参数：" + ((MissingServletRequestParameterException) e).getParameterName());
        }
        if (e instanceof MethodArgumentTypeMismatchException) {
            return ResponseResult.error("请求参数格式错误：" + ((MethodArgumentTypeMismatchException) e).getName());
        }
        if (e instanceof HttpRequestMethodNotSupportedException) {
            return ResponseResult.error("不支持该请求方式");
        }
        if (e.getCause() instanceof java.sql.SQLIntegrityConstraintViolationException) {
            if (e.getMessage() != null && e.getMessage().contains("cannot be null")) {
                return ResponseResult.error("必填字段不能为空！");
            } else if (e.getMessage() != null && e.getMessage().contains("foreign key constraint")) {
                return ResponseResult.error("该数据可能存在关联数据，请处理后再进行该操作！");
            }
        }
        if (e instanceof ServiceException) {
            return ResponseResult.error(e.getMessage());
        }
        return ResponseResult.error("服务器繁忙，请稍后重试");
    }
}
