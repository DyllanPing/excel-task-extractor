package com.unicom.video_server.component;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.unicom.video_server.constant.ElemeApiConstants;
import com.unicom.video_server.utils.ElemeSignUtil;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Slf4j
@Component
public class ElemeTestRunner{

    private static final MediaType JSONMediaType = MediaType.parse("application/json; charset=utf-8");

    private static String SANDBOX_URL;
    private static String APP_KEY;
    private static String APP_SECRET;
    private static String SUPPLY_ID;

    private static final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build();

    @Value("${eleme.sandboxUrl}")
    public void setSandboxUrl(String sandboxUrl) {
        SANDBOX_URL = sandboxUrl;
    }

    @Value("${eleme.appKey}")
    public void setAppKey(String appKey) {
        APP_KEY = appKey;
    }

    @Value("${eleme.appSecret}")
    public void setAppSecret(String appSecret) {
        APP_SECRET = appSecret;
    }

    @Value("${eleme.supplyId}")
    public void setSupplyId(String supplyId) {
        SUPPLY_ID = supplyId;
    }

    public static void main(String[] args) {
        String licenseNo = "123456789123456789";

        try {
            JSONObject businessParams = new JSONObject();
            businessParams.put("supplyId", SUPPLY_ID);
            businessParams.put("licenseNo", licenseNo);

            JSONObject params = new JSONObject();
            params.put("licenseCheckDTO", businessParams);

            long timestamp = System.currentTimeMillis();

            JSONObject requestBody = new JSONObject();
            requestBody.put("token", "");
            requestBody.put("c_token", "");
            requestBody.put("nop", "1.0.0");
            requestBody.put("metas", new JSONObject() {{
                put("app_key", APP_KEY);
                put("timestamp", timestamp);
            }});
            requestBody.put("params", params);
            requestBody.put("action", ElemeApiConstants.VALIDATE_SHOP_VIDEO_STATUS);
            requestBody.put("id", ElemeSignUtil.generateId());
            requestBody.put("signature", "");

            String signature = ElemeSignUtil.generateSign(requestBody, APP_SECRET);
            requestBody.put("signature", signature);

            log.info("========== 测试淘宝门店是否入驻查询 ==========");
            log.info("请求URL: {}", SANDBOX_URL);
            log.info("请求参数: {}", requestBody.toJSONString());

            Request request = new Request.Builder()
                    .url(SANDBOX_URL)
                    .post(RequestBody.create(JSONMediaType, requestBody.toJSONString()))
                    .addHeader("Content-Type", "application/json;charset=UTF-8")
                    .addHeader("c_token", "{\"u_token\":\"\"}")
                    .addHeader("origin", "https://open.shop.ele.me")
                    .addHeader("referer", "https://open.shop.ele.me/")
                    .addHeader("user-agent", "Mozilla/5.0 (Windows NT 10.0; Win64, x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/147.0.0.0 Safari/537.36 Edg/147.0.0.0")
                    .build();

            try (Response response = client.newCall(request).execute()) {
                if (response.body() != null) {
                    String responseBody = response.body().string();
                    log.info("响应结果: {}", responseBody);
                    JSONObject jsonResponse = JSON.parseObject(responseBody);
                    boolean result = jsonResponse.getBooleanValue("result");
                    log.info("门店是否入驻: {}", result ? "已入驻" : "未入驻");
                }
            }
            log.info("========== 测试完成 ==========");
        } catch (Exception e) {
            log.error("测试失败: ", e);
        }
    }

//    @Override
//    public void run(String... args) throws Exception {
//        log.info("开始测试淘宝门店是否入驻查询...");
//        main(args);
//    }
}
