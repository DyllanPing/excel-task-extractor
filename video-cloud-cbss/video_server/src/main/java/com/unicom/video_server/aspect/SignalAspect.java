//package com.unicom.video_server.aspect;
//
//import com.unicom.handler.ServiceException;
//import com.unicom.role_right_shiro.service.LoginService;
//import com.unicom.role_right_shiro.vo.SecretVO;
//import com.unicom.utils.RedisComponent;
//import com.unicom.video_server.utils.HmacUtil;
//import lombok.extern.slf4j.Slf4j;
//import org.aspectj.lang.annotation.Aspect;
//import org.aspectj.lang.annotation.Before;
//import org.aspectj.lang.annotation.Pointcut;
//import org.springframework.stereotype.Component;
//import org.springframework.web.context.request.RequestContextHolder;
//import org.springframework.web.context.request.ServletRequestAttributes;
//
//import javax.annotation.Resource;
//import javax.servlet.http.HttpServletRequest;
//
///**
// * @auth yangmao
// * @date 2024/8/28 9:49
// * @description
// */
//@Slf4j
//@Component
//@Aspect
//public class SignalAspect {
//    @Resource
//    private LoginService loginService;
//
//    @Resource
//    private RedisComponent redisComponent;
//
//    @Pointcut("(execution(public * com.unicom.video_server.controller.OpenApiController.*(..)))")
//    public void signalAspect() {
//    }
//
//    @Before("signalAspect()")
//    public void before() {
//        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
//        if (attributes != null) {
//            HttpServletRequest request = attributes.getRequest();
//            String appKey = request.getHeader("appKey");
//            String requestTime = request.getHeader("timestamp");
//            String signature = request.getHeader("signature");
//            if (redisComponent.hasKey(appKey + requestTime)) {
//                throw new ServiceException("不可重复请求");
//            }
//            //判断时间是否小于5分钟
////            if (requestTime == null || System.currentTimeMillis() - Long.parseLong(requestTime) > 5 * 60 * 1000 ||
////                    System.currentTimeMillis() - Long.parseLong(requestTime) < 0) {
////                throw new ServiceException("时间错误");
////            }
//            SecretVO secret = loginService.getHmacSecret(appKey);
//            if (secret == null) {
//                throw new ServiceException("appKey错误");
//            }
//            if (!HmacUtil.verifySign(signature, appKey, secret.getAppId() + requestTime + secret.getAppSecret())) {
//                throw new ServiceException("signature错误");
//            }
//            redisComponent.set(appKey + requestTime, 1, 300);
//        }
//    }
//
//}
