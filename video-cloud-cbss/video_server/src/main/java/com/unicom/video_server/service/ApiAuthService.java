package com.unicom.video_server.service;

import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;

/**
 * API认证和调用的服务接口
 */
public interface ApiAuthService {

    /**
     * 从认证API获取访问令牌
     * @return 访问令牌字符串
     */
    String getAccessToken();

    /**
     * 使用访问令牌进行认证API调用
     * @param endpoint 要调用的API端点（例如："/api/recv/validateLicNoBatch"）
     * @param requestBody 要发送的请求体
     * @param method 要使用的HTTP方法
     * @return API调用的响应
     */
    ResponseEntity<String> doAuthenticatedApi(String endpoint, Object requestBody, HttpMethod method);

    /**
     * 用于执行POST API调用的便捷方法
     * @param endpoint 要调用的API端点
     * @param requestBody 要发送的请求体
     * @return API调用的响应
     */
    ResponseEntity<String> postApi(String endpoint, Object requestBody);

    /**
     * 用于执行GET API调用的便捷方法
     * @param endpoint 要调用的API端点
     * @return API调用的响应
     */
    ResponseEntity<String> getApi(String endpoint);

    /**
     * 获取当前访问令牌而不触发刷新
     * @return 当前访问令牌，如果不可用则返回null
     */
    String getCurrentToken();

    /**
     * 清除当前令牌（用于测试或手动刷新）
     */
    void clearToken();

    /**
     * 检查当前令牌是否已过期
     * @return 如果令牌已过期或不存在则返回true，否则返回false
     */
    boolean isTokenExpired();

    /**
     * 强制刷新访问令牌
     */
    void refreshToken();
}
