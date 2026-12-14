package com.unicom.role_right_shiro.handler;

import com.unicom.common.IConstants;
import com.unicom.handler.BaseExceptionHandler;
import com.unicom.handler.LoginServiceException;
import com.unicom.utils.ResponseResult;
import lombok.extern.slf4j.Slf4j;
import org.apache.shiro.authc.AuthenticationException;
import org.apache.shiro.authc.ExpiredCredentialsException;
import org.apache.shiro.authc.IncorrectCredentialsException;
import org.apache.shiro.authc.UnknownAccountException;
import org.apache.shiro.authz.UnauthenticatedException;
import org.apache.shiro.authz.UnauthorizedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.List;
import java.util.stream.Collectors;

@ControllerAdvice
@Slf4j
public class RoleRightExceptionHandler extends BaseExceptionHandler {
    @ExceptionHandler(value = Exception.class)
    @ResponseBody
    @Override
    public ResponseResult<String> exceptionHandler(Exception e) {
        log.error("发生异常：{}", e.getMessage(), e);


        if (e instanceof UnauthorizedException) {
            return ResponseResult.error("权限不足， 不能访问!");
        }
        if (e instanceof UnauthenticatedException) {
            return ResponseResult.responseResult(401, "登录已失效，请重新登录!");
        }
        if(e instanceof MethodArgumentNotValidException){
            List<String> fieldErrorList = ((MethodArgumentNotValidException) e).getBindingResult().getFieldErrors().stream().map(
                    temp->temp.getDefaultMessage()
            ).collect(Collectors.toList());

            return ResponseResult.error(fieldErrorList.toString());
        }
        if (e instanceof AuthenticationException) {
            if (e instanceof LoginServiceException) {
                return ResponseResult.error("您的账号已超过30天未登录，请使用手机验证码登录");
            }

            if (e instanceof IncorrectCredentialsException) {
                return ResponseResult.error(IConstants.LOGIN_ERROR_MESSAGE);
            }

            if (e instanceof UnknownAccountException) {
                return ResponseResult.error(IConstants.LOGIN_ERROR_MESSAGE);
            }
            if (e instanceof ExpiredCredentialsException) {
                return ResponseResult.error(e.getMessage());
            }
            return ResponseResult.error(IConstants.LOGIN_ERROR_MESSAGE);
        }
        return super.exceptionHandler(e);
    }


}
