package com.unicom.video_server.component;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.unicom.video_server.config.ElemeConfig;
import com.unicom.video_server.constant.ElemeApiConstants;
import com.unicom.video_server.dto.ElemeDeviceInfoDTO;
import com.unicom.video_server.dto.SetVideoStatusDTO;
import com.unicom.video_server.dto.SyncShopVideoDTO;
import com.unicom.video_server.utils.ElemeSignUtil;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
public class ElemeComponent {

    private static final MediaType JSONMediaType = MediaType.parse("application/json; charset=utf-8");

    private static class LazyHolder {
        static final OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .build();
    }

    public static OkHttpClient getClient() {
        return LazyHolder.client;
    }

    @Resource
    private ElemeConfig elemeConfig;

    public boolean validateShopVideoStatus(String licenseNo) throws Exception {
        JSONObject businessParams = new JSONObject();
        businessParams.put("supplyId", elemeConfig.getSupplyId());
        businessParams.put("licenseNo", licenseNo);

        JSONObject params = new JSONObject();
        params.put("licenseCheckDTO", businessParams);

        long timestamp = System.currentTimeMillis();

        JSONObject requestBody = new JSONObject();
        requestBody.put("token", "");
        requestBody.put("c_token", "");
        requestBody.put("nop", "1.0.0");
        requestBody.put("metas", new JSONObject() {{
            put("app_key", elemeConfig.getAppKey());
            put("timestamp", timestamp);
        }});
        requestBody.put("params", params);
        requestBody.put("action", ElemeApiConstants.VALIDATE_SHOP_VIDEO_STATUS);
        requestBody.put("id", ElemeSignUtil.generateId());
        requestBody.put("signature", "");

        String signature = ElemeSignUtil.generateSign(requestBody, elemeConfig.getAppSecret());
        requestBody.put("signature", signature);

        log.info("========== 淘宝门店是否入驻查询 ==========");
        log.info("请求URL: {}", elemeConfig.getSandboxUrl());
        log.info("请求参数: {}", requestBody.toJSONString());

        Request request = new Request.Builder()
                .url(elemeConfig.getSandboxUrl())
                .post(RequestBody.create(JSONMediaType, requestBody.toJSONString()))
                .addHeader("Content-Type", "application/json;charset=UTF-8")
                .addHeader("c_token", "{\"u_token\":\"\"}")
                .addHeader("origin", "https://open.shop.ele.me")
                .addHeader("referer", "https://open.shop.ele.me/")
                .addHeader("user-agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/147.0.0.0 Safari/537.36 Edg/147.0.0.0")
                .build();

        try (Response response = getClient().newCall(request).execute()) {
            if (response.body() != null) {
                String responseBody = response.body().string();
                log.info("响应结果: {}", responseBody);
                JSONObject jsonResponse = JSON.parseObject(responseBody);
                return jsonResponse.getBooleanValue("result");
            }
        }
        return false;
    }

    public JSONObject syncShopVideoDevices(SyncShopVideoDTO syncShopVideoDTO) throws Exception {
        // TODO 恢复美团推送 - 注释淘宝真实调用，改为模拟请求
//        log.info("========== 淘宝设备信息同步(模拟) ==========");
//        log.info("模拟请求参数: licenseNo={}, operateType={}, deviceList={}",
//                syncShopVideoDTO.getLicenseNo(),
//                syncShopVideoDTO.getOperateType(),
//                syncShopVideoDTO.getDeviceList());
//
//        JSONObject mockResult = new JSONObject();
//        mockResult.put("result", true);
//        mockResult.put("message", "模拟成功");
//        log.info("模拟响应结果: {}", mockResult.toJSONString());
//        return mockResult;

        // 以下为淘宝真实调用代码，暂时注释

        JSONObject deviceList = new JSONObject();
        List<JSONObject> deviceJsonList = new ArrayList<>();
        for (ElemeDeviceInfoDTO device : syncShopVideoDTO.getDeviceList()) {
            JSONObject deviceJson = new JSONObject();
            deviceJson.put("deviceSn", device.getDeviceSn());
            deviceJson.put("deviceName", device.getDeviceName());
            deviceJson.put("subType", device.getSubType());
            if (device.getOutChannel() != null) {
                deviceJson.put("outChannel", device.getOutChannel());
            }
            deviceJsonList.add(deviceJson);
        }

        JSONObject businessParams = new JSONObject();
        businessParams.put("supplyId", syncShopVideoDTO.getSupplyId());
        businessParams.put("licenseNo", syncShopVideoDTO.getLicenseNo());
        businessParams.put("operateType", syncShopVideoDTO.getOperateType());
        businessParams.put("deviceList", deviceJsonList);
        if (syncShopVideoDTO.getShopId() != null) {
            businessParams.put("shopId", syncShopVideoDTO.getShopId());
        }

        JSONObject params = new JSONObject();
        params.put("licenseDeviceInfo", businessParams);

        long timestamp = System.currentTimeMillis();

        JSONObject requestBody = new JSONObject();
        requestBody.put("token", "");
        requestBody.put("c_token", "");
        requestBody.put("nop", "1.0.0");
        requestBody.put("metas", new JSONObject() {{
            put("app_key", elemeConfig.getAppKey());
            put("timestamp", timestamp);
        }});
        requestBody.put("params", params);
        requestBody.put("action", ElemeApiConstants.SYNC_SHOP_VIDEO_DEVICES);
        requestBody.put("id", ElemeSignUtil.generateId());
        requestBody.put("signature", "");

        String signature = ElemeSignUtil.generateSign(requestBody, elemeConfig.getAppSecret());
        requestBody.put("signature", signature);

        log.info("========== 淘宝设备信息同步 ==========");
        log.info("请求URL: {}", elemeConfig.getSandboxUrl());
        log.info("请求参数: {}", requestBody.toJSONString());

        Request request = new Request.Builder()
                .url(elemeConfig.getSandboxUrl())
                .post(RequestBody.create(JSONMediaType, requestBody.toJSONString()))
                .addHeader("Content-Type", "application/json;charset=UTF-8")
                .addHeader("c_token", "{\"u_token\":\"\"}")
                .addHeader("origin", "https://open.shop.ele.me")
                .addHeader("referer", "https://open.shop.ele.me/")
                .addHeader("user-agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/147.0.0.0 Safari/537.36 Edg/147.0.0.0")
                .build();

        try (Response response = getClient().newCall(request).execute()) {
            if (response.body() != null) {
                String responseBody = response.body().string();
                log.info("响应结果: {}", responseBody);
                return JSON.parseObject(responseBody);
            }
        }
        return null;
    }

    public JSONObject setVideoStatus(SetVideoStatusDTO setVideoStatusDTO) throws Exception {
        JSONObject businessParams = new JSONObject();
        businessParams.put("supplyId", setVideoStatusDTO.getSupplyId());
        businessParams.put("deviceSn", setVideoStatusDTO.getDeviceSn());
        businessParams.put("deviceStatus", setVideoStatusDTO.getDeviceStatus());
        businessParams.put("statusChangeTime", setVideoStatusDTO.getStatusChangeTime());
        if (setVideoStatusDTO.getOutChannel() != null) {
            businessParams.put("outChannel", setVideoStatusDTO.getOutChannel());
        }
        if (setVideoStatusDTO.getDeviceStatusChangeReason() != null) {
            businessParams.put("deviceStatusChangeReason", setVideoStatusDTO.getDeviceStatusChangeReason());
        }

        JSONObject params = new JSONObject();
        params.put("videoDeviceDTO", businessParams);

        long timestamp = System.currentTimeMillis();

        JSONObject requestBody = new JSONObject();
        requestBody.put("token", "");
        requestBody.put("c_token", "");
        requestBody.put("nop", "1.0.0");
        requestBody.put("metas", new JSONObject() {{
            put("app_key", elemeConfig.getAppKey());
            put("timestamp", timestamp);
        }});
        requestBody.put("params", params);
        requestBody.put("action", ElemeApiConstants.SET_VIDEO_STATUS);
        requestBody.put("id", ElemeSignUtil.generateId());
        requestBody.put("signature", "");

        String signature = ElemeSignUtil.generateSign(requestBody, elemeConfig.getAppSecret());
        requestBody.put("signature", signature);

        log.info("========== 淘宝变更设备状态 ==========");
        log.info("请求URL: {}", elemeConfig.getSandboxUrl());
        log.info("请求参数: {}", requestBody.toJSONString());

        Request request = new Request.Builder()
                .url(elemeConfig.getSandboxUrl())
                .post(RequestBody.create(JSONMediaType, requestBody.toJSONString()))
                .addHeader("Content-Type", "application/json;charset=UTF-8")
                .addHeader("c_token", "{\"u_token\":\"\"}")
                .addHeader("origin", "https://open.shop.ele.me")
                .addHeader("referer", "https://open.shop.ele.me/")
                .addHeader("user-agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/147.0.0.0 Safari/537.36 Edg/147.0.0.0")
                .build();

        try (Response response = getClient().newCall(request).execute()) {
            if (response.body() != null) {
                String responseBody = response.body().string();
                log.info("响应结果: {}", responseBody);
                return JSON.parseObject(responseBody);
            }
        }
        return null;
    }
}
