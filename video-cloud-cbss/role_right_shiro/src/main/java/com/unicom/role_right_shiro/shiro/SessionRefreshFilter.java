package com.unicom.role_right_shiro.shiro;

import lombok.extern.slf4j.Slf4j;
import org.apache.shiro.web.filter.AccessControlFilter;
import org.apache.shiro.web.util.WebUtils;

import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;

/**
 * 会话自动续期过滤器
 * 每次请求都会刷新session的过期时间，实现"滑动过期"效果
 * 只要用户一直在操作，会话就永远不会过期
 */
@Slf4j
public class SessionRefreshFilter extends AccessControlFilter {

    @Override
    protected boolean isAccessAllowed(ServletRequest request, ServletResponse response, Object mappedValue) {
        // 刷新session过期时间
        try {
            org.apache.shiro.subject.Subject subject = getSubject(request, response);
            if (subject != null && subject.getSession() != null) {
                // touch() 方法会刷新session的过期时间
                subject.getSession().touch();
                log.debug("Session自动续期成功, SessionId: {}", subject.getSession().getId());
            }
        } catch (Exception e) {
            log.warn("Session自动续期失败: {}", e.getMessage());
        }
        return true;
    }

    @Override
    protected boolean onAccessDenied(ServletRequest request, ServletResponse response) {
        return true;
    }
}
