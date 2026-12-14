package com.unicom.video_server.component;

import com.alibaba.fastjson.JSON;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.unicom.role_right_shiro.mapper.UserMapper;
import com.unicom.role_right_shiro.vo.MeiTuanSecretVO;
import com.unicom.video_server.dto.AiConfigureDeviceDTO;
import com.unicom.video_server.utils.UnzippingInterceptorUtil;
import com.unicom.video_server.utils.meituan.BodyStr;
import com.unicom.video_server.utils.meituan.MeiTuanRSAUtil;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import okhttp3.logging.HttpLoggingInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
public class MeiTuanComponent {

    @Resource
    private UserMapper userMapper;

    private static class LazyHolder {
        static final OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .addInterceptor(new UnzippingInterceptorUtil())
                .addInterceptor(new HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BODY))
                .build();
    }

    public static OkHttpClient getClient() {
        return LazyHolder.client;
    }

    private Request publicPostRequest(String url, BodyStr requestBody) throws Exception {

        // 1. 复用ObjectMapper并配置
        ObjectMapper mapper = new ObjectMapper();
        mapper.setSerializationInclusion(JsonInclude.Include.NON_NULL);

        // 2. 生成原始JSON请求体（无需加密）
        String jsonBody = mapper.writeValueAsString(requestBody);

        // 3. 创建RequestBody（与Postman的raw模式一致）
        MediaType JSONMediaType = MediaType.parse("application/json; charset=utf-8");
        RequestBody body = RequestBody.create(JSONMediaType, jsonBody);

        // 4. 生成签名（基于原始JSON请求体）
        long timestamp = System.currentTimeMillis();
        MeiTuanSecretVO meiTuanSecretVO = userMapper.getMeituanSecret("8");
        BodyStr obj = mapper.readValue(jsonBody, BodyStr.class);
        jsonBody =MeiTuanRSAUtil.toJsonForSignature(obj);
        String signature = MeiTuanRSAUtil.getSignature(
                meiTuanSecretVO.getAppId(), meiTuanSecretVO.getAppSecret(), jsonBody, timestamp,meiTuanSecretVO.getVersion()
        );
//        String signature = MeiTuanRSAUtil.getSignature(
//                appId, appSecret, jsonBody, timestamp, version
//        );//4842355EB77B5CE62564AD0E75267349A26B012ADD45E02C3F0D160BEC2BEDC0

        // 5. 构建请求（完全对齐Postman结构）
        return new Request.Builder()
                .url(url)
                .post(body)
                .addHeader("appId", meiTuanSecretVO.getAppId())
                .addHeader("version", meiTuanSecretVO.getVersion())
                .addHeader("timestamp", String.valueOf(timestamp))
                .addHeader("signature", signature)
                .addHeader("Content-Type", "application/json") // 显式声明
                .build();
    }


    public Response syncBind(BodyStr bodyStr) throws Exception {
        MeiTuanSecretVO meiTuanSecretVO = userMapper.getMeituanSecret("8");
        Request request = publicPostRequest(meiTuanSecretVO.getUrl() + "/foodsafety/api/auth/sync/bind", bodyStr);
        return getClient().newCall(request).execute();
    }

    public Response syncUnbind(BodyStr bodyStr) throws Exception {
        MeiTuanSecretVO meiTuanSecretVO = userMapper.getMeituanSecret("8");
        Request request = publicPostRequest(meiTuanSecretVO.getUrl() + "/foodsafety/api/auth/sync/unbind", bodyStr);
        return getClient().newCall(request).execute();
    }

}
