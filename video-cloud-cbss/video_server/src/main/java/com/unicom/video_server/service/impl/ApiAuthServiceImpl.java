package com.unicom.video_server.service.impl;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.unicom.handler.ServiceException;
import com.unicom.utils.RedisComponent;
import com.unicom.video_server.config.MclzApiProperties;
import com.unicom.video_server.constant.ApiUrlConstants;
import com.unicom.video_server.dto.ApiResult;
import com.unicom.video_server.dto.AuthTokenResp;
import com.unicom.video_server.enums.ApiResponseEnum;
import com.unicom.video_server.service.ApiAuthService;
import com.unicom.video_server.utils.Sm4Util;
import lombok.extern.slf4j.Slf4j;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 服务器API认证实现类
 * 处理令牌获取并提供认证API调用
 * 使用示例:
 * <p>1. 基本API调用:<code>ResponseEntity<String> response = apiAuthUtil.postApi("/api/data", requestData);</code></p>
 * <p>2. 指定响应类型为List<String>:<code>ResponseEntity<String> response = apiAuthUtil.postApi("/api/data", requestData, List.class);</code></p>
 * 3. 指定响应类型为自定义类:
 *    <code>ResponseEntity<String> response = apiAuthUtil.postApi("/api/data", requestData, MyCustomClass.class);</code>
 * 4. 指定响应类型为复杂泛型类型:
 *    <code>TypeReference<List<MyCustomClass>> typeRef = new TypeReference<List<MyCustomClass>>() {};</code>
 *    <code>ResponseEntity<String> response = apiAuthUtil.postApiWithRef("/api/data", requestData, typeRef);</code>
 */
@Component
@Slf4j
public class ApiAuthServiceImpl implements ApiAuthService {

    private static final Logger logger = LoggerFactory.getLogger(ApiAuthServiceImpl.class);

	@Value("${videoPlatform.accessId}")
	private String accessId;

	@Value("${videoPlatform.accessSecret}")
	private String accessSecret;

    // Redis中存储令牌的键名
    private static final String ACCESS_TOKEN_KEY = "mclz_api_access_token";

    private final MclzApiProperties apiProperties;
    private final RestTemplate restTemplate;
    private final RedisComponent redisUtil;

    public ApiAuthServiceImpl(MclzApiProperties apiProperties, RedisComponent redisUtil) {
        this.apiProperties = apiProperties;
        this.redisUtil = redisUtil;
        this.restTemplate = new RestTemplate();
    }

    /**
     * 从认证API获取访问令牌
     * @return 访问令牌字符串
     */
    public String getAccessToken() {
        // 检查Redis中是否有有效的令牌
        String cachedToken = (String) redisUtil.get(ACCESS_TOKEN_KEY);
        if (cachedToken != null) {
            logger.info("使用Redis中的访问令牌");
            return cachedToken;
        }

        // 获取新令牌
        synchronized (this) {
            // 获取锁后再次检查Redis
            cachedToken = (String) redisUtil.get(ACCESS_TOKEN_KEY);
            if (cachedToken != null) {
                logger.debug("使用Redis中的访问令牌");
                return cachedToken;
            }

            try {
                // 构建令牌请求
				JSONObject jsonObject = new JSONObject();
				jsonObject.put("clientId", apiProperties.getClientId());
				jsonObject.put("clientSecret", apiProperties.getClientSecret());

                String tokenUrl = apiProperties.getBaseUrl() + ApiUrlConstants.AUTH_TOKEN;

                JSONObject response = sendPost(tokenUrl, jsonObject.toJSONString());

                if (response.getString("code").equals(ApiResponseEnum.SUCCESS.getCode())) {
                    // 使用Result<AuthResponse>解析响应
                    ApiResult<AuthTokenResp> apiResult = new ObjectMapper().readValue(response.toJSONString(),
                        new TypeReference<ApiResult<AuthTokenResp>>() {});

                    if (apiResult.isSuccess() && apiResult.getData() != null && apiResult.getData().getAccessToken() != null) {
                        String newToken = apiResult.getData().getAccessToken();

                        // 将令牌存储到Redis中并设置过期时间
                        redisUtil.set(ACCESS_TOKEN_KEY, newToken, apiProperties.getTokenExpiresIn(), TimeUnit.SECONDS);

                        logger.info("成功获取新的访问令牌并存储到Redis");
                        return newToken;
                    } else {
                        logger.error("获取令牌失败。错误代码：{}，错误消息：{}", apiResult.getCode(), apiResult.getMessage());
                        throw new RuntimeException("获取令牌失败。错误代码：" + apiResult.getCode() + "，错误消息：" + apiResult.getMessage());
                    }
                } else {
                    logger.error("获取令牌失败。HTTP状态：{}, message: {}", response.getString("code"), response.getString("message"));
                    throw new RuntimeException("获取令牌失败。HTTP状态：" + response.getString("code") + " message: " + response.getString("message"));
                }
            } catch (Exception e) {
                logger.error("获取访问令牌时出错", e);
                throw new RuntimeException("获取访问令牌时出错", e);
            }
        }
    }

    /**
     * 使用访问令牌进行认证API调用
     * @param endpoint 要调用的API端点（例如："/api/recv/validateLicNoBatch"）
     * @param requestBody 要发送的请求体
     * @param method 要使用的HTTP方法
     * @return API调用的响应
     */
    public ResponseEntity<String> doAuthenticatedApi(String endpoint, Object requestBody, HttpMethod method) {
        return callAuthenticatedApi(endpoint, requestBody, method);
    }

    /**
     * 使用访问令牌进行认证API调用，允许指定响应数据的解析类型
     *
     * @param endpoint 要调用的API端点（例如："/api/recv/validateLicNoBatch"）
     * @param requestBody 要发送的请求体
     * @param method 要使用的HTTP方法
     * @param responseTypeClass 响应数据解析类型
     * @return API调用的响应
     */
    public <T> ResponseEntity<T> doAuthenticatedApi(String endpoint, Object requestBody, HttpMethod method, Class<T> responseTypeClass) {
        return callAuthenticatedApi(endpoint, requestBody, method, responseTypeClass);
    }

    /**
     * 使用访问令牌进行认证API调用，允许指定响应数据的解析类型引用
     *
     * @param endpoint 要调用的API端点（例如："/api/recv/validateLicNoBatch"）
     * @param requestBody 要发送的请求体
     * @param method 要使用的HTTP方法
     * @param responseTypeRef 响应数据解析类型引用，用于复杂泛型类型
     * @return API调用的响应
     */
    public <T> ResponseEntity<T> doAuthenticatedApiWithRef(String endpoint, Object requestBody, HttpMethod method, TypeReference<T> responseTypeRef) {
        return callAuthenticatedApiWithRef(endpoint, requestBody, method, responseTypeRef);
    }

    /**
	 * 使用访问令牌进行认证API调用
	 *
	 * @param endpoint    要调用的API端点（例如："/api/recv/validateLicNoBatch"）
	 * @param requestBody 要发送的请求体
	 * @param method      要使用的HTTP方法
	 * @return API调用的响应
	 */
    public ResponseEntity<String> callAuthenticatedApi(String endpoint, Object requestBody, HttpMethod method) {
        return callAuthenticatedApi(endpoint, requestBody, method, String.class);
    }

    /**
     * 使用访问令牌进行认证API调用，允许指定响应数据的解析类型
     *
     * @param endpoint    要调用的API端点（例如："/api/recv/validateLicNoBatch"）
     * @param requestBody 要发送的请求体
     * @param method      要使用的HTTP方法
     * @param responseTypeClass 响应数据解析类型
     * @return API调用的响应
     */
    public <T> ResponseEntity<T> callAuthenticatedApi(String endpoint, Object requestBody, HttpMethod method, Class<T> responseTypeClass) {
		String fullUrl = apiProperties.getBaseUrl() + endpoint;
		try {
			logger.info("API Request - URL: {}, Method: {}, Params: {}", fullUrl, method, requestBody != null ? new ObjectMapper().writeValueAsString(requestBody) : "");
		} catch (Exception e) {
			logger.warn("Failed to log request", e);
		}
        String token = getAccessToken();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(token);

        Object finalRequestBody = requestBody;
        if (requestBody != null) {
            try {
                // 将请求体转换为JSON字符串
                String jsonRequestBody = new ObjectMapper().writeValueAsString(requestBody);

                // 使用SM4加密
                String encryptedData = Sm4Util.encrypt(jsonRequestBody, apiProperties.getClientSecret().substring(0, 16));

                // 构造加密后的请求体 {"cipher_data": "加密后的字符串"}
                Map<String, String> encryptedRequest = new HashMap<>();
                encryptedRequest.put("cipher_data", encryptedData);
                finalRequestBody = encryptedRequest;
            } catch (Exception e) {
                logger.error("加密请求参数时出错", e);
                throw new RuntimeException("加密请求参数时出错", e);
            }
        }

        HttpEntity<Object> entity = new HttpEntity<>(finalRequestBody, headers);

        try {
            ResponseEntity<String> response = restTemplate.exchange(fullUrl, method, entity, String.class);
			logger.info("API Response (Raw) - URL: {}, Status: {}, Body: {}", fullUrl, response.getStatusCode(), response.getBody());
			if (response.getStatusCode() == HttpStatus.OK) {
                try {
                    // 解析响应中的加密数据
                    ApiResult<String> apiResult = new ObjectMapper().readValue(response.getBody(),
                        new TypeReference<ApiResult<String>>() {});

                    if (!apiResult.isSuccess()) {
                        throw new ApiResponseFailureException(apiResult.getCode(), apiResult.getMessage());
                    }

                    if (apiResult.isSuccess() && apiResult.getData() != null) {
                        String encryptedResponseData = apiResult.getData();
                        String decryptedData = Sm4Util.decrypt(encryptedResponseData, apiProperties.getClientSecret().substring(0, 16));
						logger.info("请求URL[{}]解密后结果: {}", fullUrl, decryptedData);

                        // 尝试将解密后的数据解析为指定类型
                        T parsedData = new ObjectMapper().readValue(decryptedData, responseTypeClass);

                        // 返回解析后的数据作为响应体
                        return new ResponseEntity<>(parsedData, response.getHeaders(), response.getStatusCode());
                    } else if (apiResult.isFailure()) {
                        // 当响应失败时，记录错误日志以便排查
                        logger.error("API调用返回错误。端点: {}，错误代码: {}，错误消息: {}，响应体: {}",
                            fullUrl, apiResult.getCode(), apiResult.getMessage(), response.getBody());
                    }
                } catch (ApiResponseFailureException e) {
                    throw e;
                } catch (Exception e) {
                    logger.warn("解密响应数据时出错，返回原始响应", e);
                    // 如果解密失败，返回原始响应
                    // 注意：这里需要转换原始响应为正确的类型
                    try {
                        T originalParsed = new ObjectMapper().readValue(response.getBody(), responseTypeClass);
                        return new ResponseEntity<>(originalParsed, response.getHeaders(), response.getStatusCode());
                    } catch (Exception parseException) {
                        logger.error("无法将原始响应解析为指定类型", parseException);
                        throw new RuntimeException("解密失败且无法解析原始响应", parseException);
                    }
                }
            }

            // 如果不是200状态，尝试解析原始响应
            try {
                // 解析响应中的错误信息
                ApiResult<String> errorResult = new ObjectMapper().readValue(response.getBody(),
                    new TypeReference<ApiResult<String>>() {});

                if (errorResult.isFailure()) {
                    // 当响应失败时，记录错误日志以便排查
                    logger.error("API调用返回错误。端点: {}，错误代码: {}，错误消息: {}，响应体: {}",
                        fullUrl, errorResult.getCode(), errorResult.getMessage(), response.getBody());
                }

                // 检查响应中是否有加密数据(data字段)，如果有则尝试解密后再解析
                if (errorResult.getData() != null) {
                    // 有加密数据，尝试解密
                    try {
                        String decryptedData = Sm4Util.decrypt(errorResult.getData(), apiProperties.getClientSecret().substring(0, 16));
                        T parsedData = new ObjectMapper().readValue(decryptedData, responseTypeClass);
                        return new ResponseEntity<>(parsedData, response.getHeaders(), response.getStatusCode());
                    } catch (Exception decryptException) {
                        logger.warn("解密非200响应数据时出错，尝试直接解析原始响应", decryptException);
                    }
                }

                // 如果没有data或解密失败，根据responseTypeClass处理
                if (responseTypeClass == String.class) {
                    // 如果目标类型是String，直接返回原始响应体
                    return new ResponseEntity<>((T) response.getBody(), response.getHeaders(), response.getStatusCode());
                } else {
                    // 如果目标类型不是String，尝试将ApiResult作为响应
                    if (responseTypeClass == ApiResult.class) {
                        return new ResponseEntity<>((T) errorResult, response.getHeaders(), response.getStatusCode());
                    } else {
                        // 对于其他类型，可能需要将ApiResult包装或处理
                        // 这里返回错误，因为无法将ApiResult结构转换为期望的类型
                        logger.error("无法将API响应转换为指定类型 {}，响应体: {}", responseTypeClass.getSimpleName(), response.getBody());
                        throw new RuntimeException("API调用失败，无法将响应转换为指定类型: " + responseTypeClass.getSimpleName());
                    }
                }
            } catch (Exception parseException) {
                logger.error("无法将非200响应解析为指定类型，端点: {}，响应体: {}", fullUrl, response.getBody(), parseException);
                // 如果无法解析为指定类型，但原始响应是ApiResult格式，返回原始响应
                if (responseTypeClass == String.class) {
                    return new ResponseEntity<>((T) response.getBody(), response.getHeaders(), response.getStatusCode());
                } else {
                    throw new RuntimeException("无法解析非200响应", parseException);
                }
            }
        } catch (HttpClientErrorException clientErrorException) {
            // 解析HttpClientErrorException响应体中的错误信息
            String errorBody = clientErrorException.getResponseBodyAsString();
            try {
                // 解析错误响应中的message
                ApiResult<String> errorResult = new ObjectMapper().readValue(errorBody,
                    new TypeReference<ApiResult<String>>() {});

                String errorMessage = errorResult.getMessage();
                if (errorMessage != null && !errorMessage.isEmpty()) {
                    logger.error("API调用失败: {}", errorMessage);
                    throw new RuntimeException("API调用失败: " + errorMessage, clientErrorException);
                } else {
                    // 如果无法解析message，使用默认错误
                    logger.error("API调用失败，响应体: {}", errorBody);
                    throw new RuntimeException("API调用失败，响应体: " + errorBody, clientErrorException);
                }
            } catch (JsonProcessingException processingException) {
                logger.warn("无法解析监管平台错误响应，端点: {}", fullUrl, processingException);
                throw clientErrorException;
			}
        } catch (Exception e) {
            logger.error("Error making authenticated API call to {}", fullUrl, e);
            throw new RuntimeException("Error making authenticated API call", e);
        }
    }

    /**
     * 使用访问令牌进行认证API调用，允许指定响应数据的解析类型引用
     *
     * @param endpoint    要调用的API端点（例如："/api/recv/validateLicNoBatch"）
     * @param requestBody 要发送的请求体
     * @param method      要使用的HTTP方法
     * @param responseTypeRef 响应数据解析类型引用，用于复杂泛型类型
     * @return API调用的响应
     */
    public <T> ResponseEntity<T> callAuthenticatedApiWithRef(String endpoint, Object requestBody, HttpMethod method, TypeReference<T> responseTypeRef) {
		String fullUrl = apiProperties.getBaseUrl() + endpoint;
		try {
			logger.info("API Request - URL: {}, Method: {}, Params: {}", fullUrl, method, requestBody != null ? new ObjectMapper().writeValueAsString(requestBody) : "");
		} catch (Exception e) {
			logger.warn("Failed to log request", e);
		}
		String token = getAccessToken();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(token);

        Object finalRequestBody = requestBody;
        if (requestBody != null) {
            try {
                // 将请求体转换为JSON字符串
                String jsonRequestBody = new ObjectMapper().writeValueAsString(requestBody);

                // 使用SM4加密
                String encryptedData = Sm4Util.encrypt(jsonRequestBody, apiProperties.getClientSecret().substring(0, 16));

                // 构造加密后的请求体 {"cipher_data": "加密后的字符串"}
                Map<String, String> encryptedRequest = new HashMap<>();
                encryptedRequest.put("cipher_data", encryptedData);
                finalRequestBody = encryptedRequest;
            } catch (Exception e) {
                logger.error("加密请求参数时出错", e);
                throw new RuntimeException("加密请求参数时出错", e);
            }
        }

        HttpEntity<Object> entity = new HttpEntity<>(finalRequestBody, headers);

        try {
            ResponseEntity<String> response = restTemplate.exchange(fullUrl, method, entity, String.class);
			logger.info("API Response (Raw) - URL: {}, Status: {}, Body: {}", fullUrl, response.getStatusCode(), response.getBody());
            if (response.getStatusCode() == HttpStatus.OK) {
                try {
                    // 解析响应中的加密数据
                    ApiResult<String> apiResult = new ObjectMapper().readValue(response.getBody(),
                        new TypeReference<ApiResult<String>>() {});

                    if (!apiResult.isSuccess()) {
                        throw new ApiResponseFailureException(apiResult.getCode(), apiResult.getMessage());
                    }

                    if (apiResult.isSuccess() && apiResult.getData() != null) {
                        String encryptedResponseData = apiResult.getData();
                        String decryptedData = Sm4Util.decrypt(encryptedResponseData, apiProperties.getClientSecret().substring(0, 16));
						logger.info("请求URL[{}]解密后结果: {}", fullUrl, decryptedData);

                        // 尝试将解密后的数据解析为指定类型引用
                        T parsedData = new ObjectMapper().readValue(decryptedData, responseTypeRef);

                        // 返回解析后的数据作为响应体
                        return new ResponseEntity<>(parsedData, response.getHeaders(), response.getStatusCode());
                    } else if (apiResult.isFailure()) {
                        // 当响应失败时，记录错误日志以便排查
                        logger.error("API调用返回错误。端点: {}，错误代码: {}，错误消息: {}，响应体: {}",
                            fullUrl, apiResult.getCode(), apiResult.getMessage(), response.getBody());
                    }
                } catch (ApiResponseFailureException e) {
                    throw e;
                } catch (Exception e) {
                    logger.warn("解密响应数据时出错，返回原始响应", e);
                    // 如果解密失败，返回原始响应
                    // 注意：这里需要转换原始响应为正确的类型
                    try {
                        T originalParsed = new ObjectMapper().readValue(response.getBody(), responseTypeRef);
                        return new ResponseEntity<>(originalParsed, response.getHeaders(), response.getStatusCode());
                    } catch (Exception parseException) {
                        logger.error("无法将原始响应解析为指定类型", parseException);
                        throw new RuntimeException("解密失败且无法解析原始响应", parseException);
                    }
                }
            }

            // 如果不是200状态，尝试解析原始响应
            try {
                // 解析响应中的错误信息
                ApiResult<String> errorResult = new ObjectMapper().readValue(response.getBody(),
                    new TypeReference<ApiResult<String>>() {});

                if (errorResult.isFailure()) {
                    // 当响应失败时，记录错误日志以便排查
                    logger.error("API调用返回错误。端点: {}，错误代码: {}，错误消息: {}，响应体: {}",
                        fullUrl, errorResult.getCode(), errorResult.getMessage(), response.getBody());
                }

                // 检查响应中是否有加密数据(data字段)，如果有则尝试解密后再解析
                if (errorResult.getData() != null) {
                    // 有加密数据，尝试解密
                    try {
                        String decryptedData = Sm4Util.decrypt(errorResult.getData(), apiProperties.getClientSecret().substring(0, 16));
                        T parsedData = new ObjectMapper().readValue(decryptedData, responseTypeRef);
                        return new ResponseEntity<>(parsedData, response.getHeaders(), response.getStatusCode());
                    } catch (Exception decryptException) {
                        logger.warn("解密非200响应数据时出错，尝试直接解析原始响应", decryptException);
                    }
                }

                // 如果没有data或解密失败，根据responseTypeRef处理
                if (String.class.equals(responseTypeRef.getType()) || String.class == responseTypeRef.getType()) {
                    // 如果目标类型是String，直接返回原始响应体
                    return new ResponseEntity<>((T) response.getBody(), response.getHeaders(), response.getStatusCode());
                } else {
                    // 对于其他类型，检查是否为ApiResult类型
                    if (responseTypeRef.getType().getTypeName().contains("ApiResult")) {
                        // 尝试将errorResult转换为目标类型
                        return new ResponseEntity<>((T) errorResult, response.getHeaders(), response.getStatusCode());
                    } else {
                        // 对于其他类型，返回错误，因为无法将ApiResult结构转换为期望的类型
                        logger.error("无法将API响应转换为指定类型 {}，响应体: {}", responseTypeRef.getType().getTypeName(), response.getBody());
                        throw new RuntimeException("API调用失败，无法将响应转换为指定类型: " + responseTypeRef.getType().getTypeName());
                    }
                }
            } catch (Exception parseException) {
                logger.error("无法将非200响应解析为指定类型，端点: {}，响应体: {}", fullUrl, response.getBody(), parseException);
                // 如果无法解析为指定类型，但原始响应是ApiResult格式，返回原始响应
                if (String.class.equals(responseTypeRef.getType()) || String.class == responseTypeRef.getType()) {
                    return new ResponseEntity<>((T) response.getBody(), response.getHeaders(), response.getStatusCode());
                } else {
                    throw new RuntimeException("无法解析非200响应", parseException);
                }
            }
        } catch (Exception e) {
            logger.error("Error making authenticated API call to {}", fullUrl, e);
            throw new RuntimeException("Error making authenticated API call", e);
        }
    }

    /**
	 * 用于执行POST API调用的便捷方法
	 *
	 * @param endpoint    要调用的API端点
	 * @param requestBody 要发送的请求体
	 * @return API调用的响应
	 */
    public ResponseEntity<String> postApi(String endpoint, Object requestBody) {
        return callWithRetry(endpoint, requestBody, HttpMethod.POST, String.class);
    }

    /**
     * 用于执行POST API调用的便捷方法，允许指定响应数据的解析类型
     *
     * @param endpoint          要调用的API端点
     * @param requestBody       要发送的请求体
     * @param responseTypeClass 响应数据解析类型
     * @return API调用的响应
     */
    public <T> ResponseEntity<T> postApi(String endpoint, Object requestBody, Class<T> responseTypeClass) {
        return callWithRetry(endpoint, requestBody, HttpMethod.POST, responseTypeClass);
    }

    /**
     * 用于执行POST API调用的便捷方法，允许指定响应数据的解析类型引用
     *
     * @param endpoint          要调用的API端点
     * @param requestBody       要发送的请求体
     * @param responseTypeRef   响应数据解析类型引用，用于复杂泛型类型
     * @return API调用的响应
     */
    public <T> ResponseEntity<T> postApiWithRef(String endpoint, Object requestBody, TypeReference<T> responseTypeRef) {
        return callWithRetryWithRef(endpoint, requestBody, HttpMethod.POST, responseTypeRef);
    }

    /**
     * 用于执行GET API调用的便捷方法
     * @param endpoint 要调用的API端点
     * @return API调用的响应
     */
    public ResponseEntity<String> getApi(String endpoint) {
        return callWithRetry(endpoint, null, HttpMethod.GET, String.class);
    }

    /**
     * 用于执行GET API调用的便捷方法，允许指定响应数据的解析类型
     *
     * @param endpoint          要调用的API端点
     * @param responseTypeClass 响应数据解析类型
     * @return API调用的响应
     */
    public <T> ResponseEntity<T> getApi(String endpoint, Class<T> responseTypeClass) {
        return callWithRetry(endpoint, null, HttpMethod.GET, responseTypeClass);
    }

    /**
     * 用于执行GET API调用的便捷方法，允许指定响应数据的解析类型引用
     *
     * @param endpoint        要调用的API端点
     * @param responseTypeRef 响应数据解析类型引用，用于复杂泛型类型
     * @return API调用的响应
     */
    public <T> ResponseEntity<T> getApiWithRef(String endpoint, TypeReference<T> responseTypeRef) {
        return callWithRetryWithRef(endpoint, null, HttpMethod.GET, responseTypeRef);
    }

    /**
     * 用于执行GET API调用的便捷方法
     * @param endpoint 要调用的API端点
     * @param encryptRequest 是否对请求进行加密（GET请求通常不需要加密参数）
     * @return API调用的响应
     */
    public ResponseEntity<String> getApi(String endpoint, boolean encryptRequest) {
        return callWithRetry(endpoint, null, HttpMethod.GET, String.class);
    }

    /**
     * 获取当前访问令牌而不触发刷新
     * @return 当前访问令牌，如果不可用则返回null
     */
    public String getCurrentToken() {
        return (String) redisUtil.get(ACCESS_TOKEN_KEY);
    }

    /**
     * 清除当前令牌（用于测试或手动刷新）
     */
    public void clearToken() {
        redisUtil.del(ACCESS_TOKEN_KEY);
        logger.debug("访问令牌已从Redis中清除");
    }

    /**
     * 检查当前令牌是否已过期
     * @return 如果令牌已过期或不存在则返回true，否则返回false
     */
    public boolean isTokenExpired() {
        // 检查Redis中是否存在令牌
        return !redisUtil.hasKey(ACCESS_TOKEN_KEY);
    }

    /**
     * 强制刷新访问令牌
     */
    public void refreshToken() {
        clearToken();
        getAccessToken(); // 这将获取一个新令牌
    }

    /**
     * 带token过期重试的API调用包装
     */
    private <T> ResponseEntity<T> callWithRetry(String endpoint, Object requestBody, HttpMethod method, Class<T> responseTypeClass) {
        try {
            return callAuthenticatedApi(endpoint, requestBody, method, responseTypeClass);
        } catch (RuntimeException e) {
            if (shouldRefreshToken(e)) {
                clearToken();
                return callAuthenticatedApi(endpoint, requestBody, method, responseTypeClass);
            }
            throw e;
        }
    }

    /**
     * 带token过期重试的API调用包装（TypeReference版本）
     */
    private <T> ResponseEntity<T> callWithRetryWithRef(String endpoint, Object requestBody, HttpMethod method, TypeReference<T> responseTypeRef) {
        try {
            return callAuthenticatedApiWithRef(endpoint, requestBody, method, responseTypeRef);
        } catch (RuntimeException e) {
            if (shouldRefreshToken(e)) {
                clearToken();
                return callAuthenticatedApiWithRef(endpoint, requestBody, method, responseTypeRef);
            }
            throw e;
        }
    }

    // 市监平台所有非成功业务码都要求刷新令牌后重试一次。
    private static class ApiResponseFailureException extends ServiceException {
        private ApiResponseFailureException(String code, String message) {
            super("监管平台调用失败，错误代码: " + code + "，错误消息: " + message);
        }
    }

    /**
     * 判断异常是否需要刷新令牌
     */
    private boolean shouldRefreshToken(RuntimeException e) {
        for (Throwable cause = e; cause != null; cause = cause.getCause()) {
            if (cause instanceof ApiResponseFailureException) {
                return true;
            }
            if (cause instanceof HttpClientErrorException
                    && ((HttpClientErrorException) cause).getStatusCode() == HttpStatus.UNAUTHORIZED) {
                return true;
            }
        }
        return false;
    }

    public static JSONObject sendPost(String url, String jsonStr) {

        CloseableHttpClient client = null;

        CloseableHttpResponse response = null;

        JSONObject result = new JSONObject();

        try {

            client = HttpClients.createDefault();

            HttpPost httpPost = new HttpPost(url);

            httpPost.setHeader("Content-Type", "application/json; charset=utf-8");

            StringEntity entity = new StringEntity(jsonStr, "UTF-8");

            httpPost.setEntity(entity);

            response = client.execute(httpPost);

            if (response.getStatusLine().getStatusCode() == 200) {

                result = JSON.parseObject(EntityUtils.toString(

                        response.getEntity(), "UTF-8"));

            }

        } catch (Exception e) {

            log.info(e.getMessage());

            throw new RuntimeException(e);

        } finally {

            //释放链接

            try {

                if (client != null) {

                    client.close();

                }

                if (response != null) {

                    response.close();

                }

            } catch (IOException e) {

                log.info(e.getMessage());

            }

        }

        return result;

    }
}
