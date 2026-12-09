package com.unicom.role_right_shiro.shiro;

import com.unicom.utils.AesEncryptUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.shiro.web.servlet.ShiroHttpServletRequest;
import org.apache.shiro.web.session.mgt.DefaultWebSessionManager;
import org.apache.shiro.web.util.WebUtils;

import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import java.io.Serializable;

/**
 * @author yangpeng
 * @version 创建时间：2020年8月10日 上午10:29:56
 * 类说明:使用传统session或者token
 */
@Slf4j
public class ShiroSession extends DefaultWebSessionManager {
    /**
     * 定义的请求头中使用的标记key，用来传递 token
     */
    private static final String AUTH_TOKEN = "authToken";

    private static final String REFERENCED_SESSION_ID_SOURCE = "Stateless request";

    private String rsaPrivateKey;

    public ShiroSession(String rsaPrivateKey) {
        super();
        //设置 shiro session 失效时间，默认为30分钟，这里可以设置时间

        setGlobalSessionTimeout(MILLIS_PER_MINUTE * 2);
        setSessionIdUrlRewritingEnabled(false);

        this.rsaPrivateKey = rsaPrivateKey;
    }


    /**
     * 根据情况获取sessionid
     *
     * @param request
     * @param response
     * @return
     */
    @Override
    protected Serializable getSessionId(ServletRequest request, ServletResponse response) {
        //获取请求头中的 AUTH_TOKEN 的值，如果请求头中有 AUTH_TOKEN 则其值为sessionId。shiro就是通过sessionId 来控制的
        String sessionId = WebUtils.toHttp(request).getHeader(AUTH_TOKEN);
        log.debug("进入session筛选");
        if (sessionId == null) {
            //如果没有携带id参数则按照父类的方式在cookie进行获取sessionId
            return super.getSessionId(request, response);
        } else {
            //请求头中如果有 authToken, 则其值为sessionId
            sessionId = AesEncryptUtil.aesDecrypt(sessionId);
            request.setAttribute(ShiroHttpServletRequest.REFERENCED_SESSION_ID_SOURCE, REFERENCED_SESSION_ID_SOURCE);
            //sessionId
            request.setAttribute(ShiroHttpServletRequest.REFERENCED_SESSION_ID, sessionId);
            request.setAttribute(ShiroHttpServletRequest.REFERENCED_SESSION_ID_IS_VALID, Boolean.TRUE);
            return sessionId;
        }
    }

}
