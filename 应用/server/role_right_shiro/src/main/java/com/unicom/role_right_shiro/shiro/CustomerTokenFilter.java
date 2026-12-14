package com.unicom.role_right_shiro.shiro;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.unicom.common.IConstants;
import com.unicom.role_right_shiro.common.RequestWrapper;
import com.unicom.role_right_shiro.utils.SessionUserUtils;
import com.unicom.utils.RSAEncrypt;
import com.unicom.utils.ResponseResult;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.digest.DigestUtils;
import org.apache.shiro.authz.UnauthenticatedException;
import org.apache.shiro.web.filter.AccessControlFilter;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.bind.annotation.RequestMethod;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

/**
 * @author yangpeng
 * @version 创建时间：2020年8月10日 下午3:33:33
 * 类说明:该方法用于过滤options试探请求以及处理加解密和使用非session的token
 */
@Slf4j
public class CustomerTokenFilter extends AccessControlFilter {
    private Cache<String, String> cache;
    private final long replayTimeOut;
    private final RedisTemplate<String, String> redisTemplate;
    private final String cacheType;
    private final boolean validate;

    private final String rsaPrivateKey;

    public CustomerTokenFilter(String cacheType, long replayTimeOut, RedisTemplate<String, String> redisTemplate, boolean validate, String rsaPrivateKey) {
        this.replayTimeOut = replayTimeOut;
        this.redisTemplate = redisTemplate;
        this.cacheType = cacheType;
        this.validate = validate;
        this.rsaPrivateKey = rsaPrivateKey;
        if (IConstants.CACHE_LOCAL.equals(cacheType))
            cache = CacheBuilder.newBuilder().expireAfterWrite(replayTimeOut, TimeUnit.SECONDS).build();
    }


    @Override
    public void doFilterInternal(ServletRequest request, ServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        ServletRequest requestWrapper = null;
        if (request instanceof HttpServletRequest) {
            String contentType = request.getContentType();
            log.debug("contentType:" + contentType);
            if (contentType == null || !contentType.contains("multipart/form-data;"))
                requestWrapper = new RequestWrapper((HttpServletRequest) request);
        }
        if (requestWrapper != null)
            super.doFilterInternal(requestWrapper, response, chain);
        else
            super.doFilterInternal(request, response, chain);
    }


    @Override
    public boolean onPreHandle(ServletRequest request, ServletResponse response, Object mappedValue) throws Exception {
        HttpServletResponse httpResponse = (HttpServletResponse) response;
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        if (httpRequest.getMethod().equals(RequestMethod.OPTIONS.name())) {
            setHeader(httpRequest, httpResponse);
            return true;
        }

        return super.onPreHandle(request, response, mappedValue);
    }

    @Override
    protected boolean isAccessAllowed(ServletRequest request, ServletResponse response, Object mappedValue)
            throws Exception {
        log.debug("进入");
        return false;
    }

    @Override
    protected boolean onAccessDenied(ServletRequest request, ServletResponse response) throws Exception {
        try {
            SessionUserUtils.getUser();
            // 刷新session过期时间，实现自动续期
            refreshSessionTimeout();
        } catch (UnauthenticatedException e) {
            response.setContentType("application/json; charset=utf-8");
            response.getOutputStream().write(JSON.toJSONString(new ResponseResult<>(401, "登录已失效，请重新登录!")).getBytes(StandardCharsets.UTF_8));
            return false;
        }
        if (!validate) {
            return true;
        }
        return validate((HttpServletRequest) request, (HttpServletResponse) response);

    }
    /**
     * 刷新session过期时间，实现滑动过期
     * 只要用户一直在操作，会话就永远不会过期
     */
    private void refreshSessionTimeout() {
        try {
            org.apache.shiro.subject.Subject subject = org.apache.shiro.SecurityUtils.getSubject();
            if (subject != null) {
                org.apache.shiro.session.Session session = subject.getSession();
                if (session != null) {
                    session.touch();
                    log.debug("Session自动续期成功, SessionId: {}", session.getId());
                }
             }
        } catch (Exception e) {
            log.warn("Session自动续期失败: {}", e.getMessage());
        }
    }

    private static boolean responseMessage(HttpServletResponse response, String message, int code) throws IOException {
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json");
        PrintWriter out = response.getWriter();
        JSONObject obj = new JSONObject();
        obj.put("message", message);
        obj.put("code", code);
        out.println(obj.toJSONString());
        return false;
    }

    /**
     * 为response设置header，实现跨域
     */
    private static void setHeader(HttpServletRequest request, HttpServletResponse response) {
        // 跨域的header设置
        response.setHeader("Access-control-Allow-Origin", request.getHeader("Origin"));
        response.setHeader("Access-Control-Allow-Methods", request.getMethod());
        response.setHeader("Access-Control-Allow-Credentials", "true");
        response.setHeader("Access-Control-Allow-Headers", request.getHeader("Access-Control-Request-Headers"));
        // 防止乱码，适用于传输JSON数据
        response.setHeader("Content-Type", "application/json;charset=UTF-8");
        response.setStatus(org.springframework.http.HttpStatus.OK.value());
    }

    private boolean validate(HttpServletRequest request, HttpServletResponse response) throws IOException {
        // 解密token数据
        String token = request.getHeader("authToken");
        String sign = RSAEncrypt.decrypt(request.getHeader("sign"));
        String[] ks = sign.split(";");
        sign = ks[0];
        String timestamp = ks[1];

        //校验是否篡改
        if (!falsifyValidate(token, timestamp, sign)) {
            return responseMessage(response, "请求校验失败！信息可能已被篡改！",
                    IConstants.RESULT_INT_ERROR);
        }
        if (!replayValidate(request, sign, timestamp)) {
            return responseMessage(response, "不能重复提交请求！",
                    IConstants.RESULT_INT_ERROR);
        }

        return true;
    }

    /**
     * 回放校验
     *
     * @param request   请求对象，用于获取请求URI以区分不同接口
     * @param sign      请求头里的签名
     * @param timestamp 时间戳
     * @return
     */
    private boolean replayValidate(HttpServletRequest request, String sign, String timestamp) {
        Long currentTime = System.currentTimeMillis();
        log.info("回放攻击校验开始.................");
        // 缓存key加入请求URI，避免同一用户同一时刻对不同接口的并发请求被误判为重复提交
        String cacheKey = sign + ":" + request.getRequestURI();
        boolean isValid;
        // 防止回放操作
        if (IConstants.CACHE_LOCAL.equals(cacheType)) {
            isValid = this.dealLocal(cacheKey, currentTime, timestamp);
        } else {
            isValid = this.dealRedis(cacheKey, currentTime, timestamp);
        }
        log.info("回放攻击校验结果：cacheType={}, 是否放行isValid={}", cacheType, isValid);
        return isValid;
    }

    private boolean dealLocal(String cacheKey, Long currentTime, String timevz) {
        // 防止回放操作 操作在缓存里
        if (cache.getIfPresent(cacheKey) != null)
            return false;

        // 如果不在回放记录里，但是这次操作与记载的时间间隔1分以上，不通过
        if (currentTime - Long.parseLong(timevz) > replayTimeOut * 1000)
            return false;

        // 将此次操作放入缓存
        cache.put(cacheKey, currentTime.toString());
        return true;
    }

    /**
     * 篡改和伪造校验
     *
     * @param token
     * @param timestamp
     * @return
     */
    private boolean falsifyValidate(String token, String timestamp, String sign) {
        // 解密token数据
        String vsString = token + timestamp;
        log.debug("组合后的数据是：" + vsString);
        return DigestUtils.md5Hex(vsString.getBytes()).equals(sign);
    }
    private boolean dealRedis(String cacheKey, Long currentTime, String timestamp) {
        log.debug("回放的签名是" + cacheKey + "  时间" + timestamp);
        // 防止回放操作 操作在缓存里
        if (redisTemplate.opsForValue().get(cacheKey) != null)
            return false;

        // 如果不在回放记录里，但是这次操作与记载的时间间隔超过replayTimeOut，不通过
        if (currentTime - Long.parseLong(timestamp) > replayTimeOut * 1000)
            return false;

        // 将此次操作放入缓存（用 setIfAbsent 原子操作，避免 setEnableTransactionSupport 全局污染 @Transactional 方法的 Redis 读取）
        Boolean isNew = redisTemplate.opsForValue().setIfAbsent(cacheKey, currentTime.toString(), replayTimeOut, TimeUnit.SECONDS);
        return isNew != null && isNew;
    }

}
