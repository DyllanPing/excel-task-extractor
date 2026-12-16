package com.unicom.video_server.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.unicom.utils.RedisComponent;
import com.unicom.video_server.config.MclzApiProperties;
import com.unicom.video_server.dto.ApiResult;
import com.unicom.video_server.dto.LicenseValidateResponseDTO;
import com.unicom.video_server.utils.Sm4Util;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

/** 仅使用模拟HTTP和Redis，不访问监管平台或真实缓存。 */
class ApiAuthServiceImplTest {
    private static final String TOKEN_KEY = "mclz_api_access_token";
    private static final String URL = "http://regulatory.test/validate";
    private static final String SECRET = "0123456789abcdef";
    private final RedisComponent redis = mock(RedisComponent.class);
    private ApiAuthServiceImpl service;
    private MockRestServiceServer server;
    private String success;

    @BeforeEach
    void setUp() {
        MclzApiProperties properties = new MclzApiProperties();
        properties.setBaseUrl("http://regulatory.test");
        properties.setClientSecret(SECRET);
        service = new ApiAuthServiceImpl(properties, redis);
        server = MockRestServiceServer.bindTo(
                (RestTemplate) ReflectionTestUtils.getField(service, "restTemplate")).build();
        when(redis.get(TOKEN_KEY)).thenReturn("cached-token");
        success = "{\"code\":\"0000\",\"data\":\""
                + Sm4Util.encrypt("{\"succNo\":[]}", SECRET) + "\"}";
    }

    @ParameterizedTest
    @ValueSource(strings = {"class", "ref", "string", "stringRef", "apiResult", "apiResultRef"})
    void successDoesNotRetry(String type) {
        expectSuccess();
        ResponseEntity<?> response = call(type);
        assertNotNull(response.getBody());
        if (response.getBody() instanceof LicenseValidateResponseDTO) {
            assertEquals(Collections.emptyList(), ((LicenseValidateResponseDTO) response.getBody()).getSuccNo());
        }
        server.verify();
        verify(redis, never()).del(TOKEN_KEY);
    }

    @ParameterizedTest
    @ValueSource(strings = {"class", "ref", "string", "stringRef", "apiResult", "apiResultRef"})
    void anyNonSuccessBusinessCodeRefreshesAndRetries(String type) {
        expectFailure("0001");
        expectSuccess();
        assertNotNull(call(type).getBody());
        server.verify();
        verify(redis).del(TOKEN_KEY);
    }

    @ParameterizedTest
    @ValueSource(strings = {"class", "ref", "string", "stringRef", "apiResult", "apiResultRef"})
    void expiredTokenIsClearedBeforeRetry(String type) {
        expectFailure("0003");
        when(redis.get(TOKEN_KEY)).thenReturn("expired-token", "fresh-token");
        server.expect(requestTo(URL)).andExpect(header("Authorization", "Bearer fresh-token"))
                .andRespond(withSuccess(success, MediaType.APPLICATION_JSON));
        assertNotNull(call(type).getBody());
        server.verify();
        org.mockito.InOrder order = inOrder(redis);
        order.verify(redis).get(TOKEN_KEY);
        order.verify(redis).del(TOKEN_KEY);
        order.verify(redis).get(TOKEN_KEY);
    }

    @ParameterizedTest
    @ValueSource(strings = {"class", "ref", "string", "stringRef", "apiResult", "apiResultRef"})
    void unauthorizedWithNonJsonBodyStillClearsToken(String type) {
        server.expect(requestTo(URL)).andRespond(withStatus(HttpStatus.UNAUTHORIZED).body("unauthorized"));
        expectSuccess();
        assertNotNull(call(type).getBody());
        server.verify();
        verify(redis).del(TOKEN_KEY);
    }

    @ParameterizedTest
    @ValueSource(strings = {"class", "ref", "string", "stringRef", "apiResult", "apiResultRef"})
    void unauthorizedWithJsonBodyStillClearsToken(String type) {
        server.expect(requestTo(URL)).andRespond(withStatus(HttpStatus.UNAUTHORIZED)
                .contentType(MediaType.APPLICATION_JSON).body("{\"code\":\"0003\",\"message\":\"expired\"}"));
        expectSuccess();
        assertNotNull(call(type).getBody());
        server.verify();
        verify(redis).del(TOKEN_KEY);
    }

    @ParameterizedTest
    @ValueSource(strings = {"class", "ref", "string", "stringRef", "apiResult", "apiResultRef"})
    void otherHttpFailureDoesNotRefreshOrRetryEvenIfMessageContains0003(String type) {
        server.expect(requestTo(URL)).andRespond(withServerError().body("request 0003 failed"));
        assertThrows(RuntimeException.class, () -> call(type));
        server.verify();
        verify(redis, never()).del(TOKEN_KEY);
    }

    @ParameterizedTest
    @ValueSource(strings = {"class", "ref", "string", "stringRef", "apiResult", "apiResultRef"})
    void secondFailureIsPropagatedWithoutThirdAttempt(String type) {
        expectFailure("0003");
        expectFailure("0003");
        RuntimeException error = assertThrows(RuntimeException.class, () -> call(type));
        Throwable cause = error;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        assertTrue(cause.getMessage().contains("0003"));
        server.verify();
        verify(redis).del(TOKEN_KEY);
    }

    private void expectFailure(String code) {
        server.expect(requestTo(URL)).andRespond(withSuccess(
                "{\"code\":\"" + code + "\",\"message\":\"failed\"}", MediaType.APPLICATION_JSON));
    }

    private void expectSuccess() {
        server.expect(requestTo(URL)).andRespond(withSuccess(success, MediaType.APPLICATION_JSON));
    }

    private ResponseEntity<?> call(String type) {
        switch (type) {
            case "class":
                return service.postApi("/validate", Collections.emptyMap(), LicenseValidateResponseDTO.class);
            case "ref":
                return service.postApiWithRef("/validate", Collections.emptyMap(),
                        new TypeReference<LicenseValidateResponseDTO>() {});
            case "string":
                return service.postApi("/validate", Collections.emptyMap());
            case "stringRef":
                return service.postApiWithRef("/validate", Collections.emptyMap(), new TypeReference<String>() {});
            case "apiResult":
                return service.postApi("/validate", Collections.emptyMap(), ApiResult.class);
            case "apiResultRef":
                return service.postApiWithRef("/validate", Collections.emptyMap(),
                        new TypeReference<ApiResult<String>>() {});
            default:
                throw new AssertionError(type);
        }
    }
}
