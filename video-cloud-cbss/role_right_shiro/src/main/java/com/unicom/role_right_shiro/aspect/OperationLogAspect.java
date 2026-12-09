package com.unicom.role_right_shiro.aspect;


import com.alibaba.fastjson2.JSON;
import com.unicom.common.IConstants;
import com.unicom.role_right_shiro.annotation.OperationLog;
import com.unicom.role_right_shiro.entity.OpenApiOperationLogEntity;
import com.unicom.role_right_shiro.entity.OperationEntity;
import com.unicom.role_right_shiro.service.OpenApiOperationLogService;
import com.unicom.role_right_shiro.service.OperationService;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.utils.RedisComponent;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.digest.DigestUtils;
import org.apache.shiro.SecurityUtils;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.validation.BindingResult;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.rmi.ServerException;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;

@Aspect
@Component
@Slf4j
public class OperationLogAspect {

    @Resource
    private OperationService operationService;

    @Resource
    private OpenApiOperationLogService openApiOperationLogService;

    @Resource
    private RedisTemplate redisTemplate;

    @Resource
    @Qualifier("logAsyncExecutor")
    private Executor logAsyncExecutor;

    @Pointcut("@annotation(com.unicom.role_right_shiro.annotation.OperationLog)||" +
            "(execution(public * com.unicom.*.controller..*.*(..))" +
            "&&!execution(public * com.unicom.*.controller..*.showPic*(..))" +
            "&&!execution(public * com.unicom.role_right_shiro.controller.LoginController.login(..))" +
            "&&!execution(public * com.unicom.role_right_shiro.controller.LoginController.loginByPhone(..)))")
    public void operationLogAspect() {

    }

    @Around("operationLogAspect()")
    public Object around(ProceedingJoinPoint joinPoint) throws Throwable {
        long beforeSecond = System.currentTimeMillis();
        //获取当前方法上注解的值
        OperationLog sysLog = ((MethodSignature) joinPoint.getSignature()).getMethod().getAnnotation(OperationLog.class);
        boolean save = false;
        if (sysLog != null) {
            save = sysLog.save();
        }
        //获取切点方法名
        String method = joinPoint.getSignature().getDeclaringTypeName() + "." + joinPoint.getSignature().getName();
        Thread thread = Thread.currentThread();
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        assert attributes != null;
        HttpServletRequest request = attributes.getRequest();
        String uri = request.getRequestURI();
        String ip = getIp(request);
        //参数处理
        StringBuilder param = new StringBuilder();
        if (joinPoint.getArgs() != null) {
            for (Object o : joinPoint.getArgs()) {
                if (null != o && !isFilterObject(o)) {
                    try {
                        Object jsonObj = JSON.toJSON(o);
                        param.append(jsonObj.toString()).append(" ");
                    } catch (Exception e) {
                        log.info(e.getMessage());
                    }
        }
        }
        }
//        log.info("公共日志-开始-当前线程{}\n--路径:{} \n--方法:{}\n--传入参数:{}\n--ip:{}", thread.getName(), uri, method, param, ip);
        // admin 接口权限：仅 admin 或地市账号可访问，其他报权限不足
        if (uri.contains("/admin") && !SessionUserUtils.isAdmin()) {
            try {
                UserInfo user = SessionUserUtils.getUser();
                Integer isCityAccount = user.getIsCityAccount();
                if (isCityAccount == null || isCityAccount != 1) {
                    throw new ServerException(IConstants.NO_PERMISSION);
                }
                // 地市账号放开所有 /admin 接口，不抛异常
            } catch (ServerException e) {
                throw e;
            } catch (Exception e) {
                throw new ServerException(IConstants.NO_PERMISSION);
            }
        }
        // 新增：针对特定接口的Redis防重判断
        if (save && "获取国标信息".equals(sysLog.value())) {
            String paramStr = param.toString();
            String redisKey = "operation_log:gb28181:" + DigestUtils.md5Hex(uri + ":" + paramStr);
            // 使用SETNX原子操作尝试设置键值（如果不存在则设置并返回true，存在则返回false）
            Boolean isNewRequest = redisTemplate.opsForValue().setIfAbsent(redisKey, "1", 60, TimeUnit.MINUTES);
            if (isNewRequest != null && !isNewRequest) {
                // Redis中已存在该键，说明是重复请求，跳过日志记录
                // 高频接口下重复请求量极大，使用 debug 级别避免日志狂刷
                if (log.isDebugEnabled()) {
                    log.debug("检测到重复请求，跳过日志记录: {}", redisKey);
                }
                // 直接执行业务逻辑并返回，不记录日志
                return joinPoint.proceed();
            }
        }
        //入库
        if (save) {
            boolean isOpenApiLog = "获取国标信息".equals(sysLog.value()) || "设备获取激活密码".equals(sysLog.value());
            // 获取用户信息
            Object object = null;
            if (!uri.contains("/openApi")) { // 避免开放接口产生大量redis缓存
                object = SecurityUtils.getSubject().getSession().getAttribute(IConstants.SESSION_USER_INFO);
            }
            Long userId = null;
            if (object != null) {
                UserInfo user = JSON.parseObject(JSON.toJSON(object).toString(), UserInfo.class);
                userId = user.getId();
            }
            if (isOpenApiLog) {
                // 国标和激活密码日志写入 open_api_operation_log 表
                OpenApiOperationLogEntity logEntity = new OpenApiOperationLogEntity();
                logEntity.setUserId(userId);
                logEntity.setIp(ip);
                logEntity.setRequestUri(uri);
                logEntity.setMethodType(request.getMethod());
                logEntity.setRequestFunction(method);
                logEntity.setParam(param.toString());
                logEntity.setDescription(sysLog.value());
                logEntity.setStatus(false);
                // 业务执行结束后统一异步落库一次，避免先 insert 再 update 的两次写库
                try {
                    Object o = joinPoint.proceed();
                    logEntity.setStatus(true);
                    return o;
                } finally {
                    logEntity.setTiming(System.currentTimeMillis() - beforeSecond);
                    logAsyncExecutor.execute(() -> {
                        openApiOperationLogService.save(logEntity);
                    });
                }
            } else {
                // 其他接口日志写入 sys_operation 表
                OperationEntity operationEntity = new OperationEntity();
                operationEntity.setUserId(userId);
                operationEntity.setIp(ip);
                operationEntity.setRequestUri(uri);
                operationEntity.setMethodType(request.getMethod());
                operationEntity.setRequestFunction(method);
                operationEntity.setParam(param.toString());
                operationEntity.setDescription(sysLog.value());
                operationEntity.setStatus(false);
                try {
                    Object o = joinPoint.proceed();
                    operationEntity.setStatus(true);
                    return o;
                } finally {
                    operationEntity.setTiming(System.currentTimeMillis() - beforeSecond);
                    logAsyncExecutor.execute(() -> {
                        operationService.save(operationEntity);
                    });
                }
            }
        }
        return joinPoint.proceed();
    }


    //获取ip
    private String getIp(HttpServletRequest request) {
        String ip = request.getHeader("x-forwarded-for");
        String unknown = "unknown";
        if (ip == null || ip.isEmpty() || unknown.equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || unknown.equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || unknown.equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_CLIENT_IP");
        }
        if (ip == null || ip.isEmpty() || unknown.equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_X_FORWARDED_FOR");
        }
        if (ip == null || ip.isEmpty() || unknown.equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        if (ip.equals("0:0:0:0:0:0:0:1")) {
            ip = "127.0.0.1";
        }
        return ip;
    }

    @SuppressWarnings("rawtypes")
    public boolean isFilterObject(final Object o) {
        Class<?> clazz = o.getClass();
        if (clazz.isArray()) {
            return clazz.getComponentType().isAssignableFrom(MultipartFile.class);
        } else if (Collection.class.isAssignableFrom(clazz)) {
            Collection collection = (Collection) o;
            for (Object value : collection) {
                if (value instanceof MultipartFile) {
                    break;
                }
            }
        } else if (Map.class.isAssignableFrom(clazz)) {
            Map map = (Map) o;
            for (Object value : map.entrySet()) {
                Map.Entry entry = (Map.Entry) value;
                if (entry.getValue() instanceof MultipartFile) {
                    break;
                }
            }
        }
        return o instanceof MultipartFile || o instanceof HttpServletRequest || o instanceof HttpServletResponse
                || o instanceof BindingResult;
    }

}

