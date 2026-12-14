package com.unicom.video_server.utils;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import org.apache.commons.codec.digest.DigestUtils;

import java.util.*;

public class ElemeSignUtil {

    public static String generateSign(JSONObject requestBody, String secret) {
        String action = requestBody.getString("action");
        String token = requestBody.getString("token");
        JSONObject metas = requestBody.getJSONObject("metas");
        JSONObject params = requestBody.getJSONObject("params");

        Map<String, Object> signParams = new TreeMap<>();
        if (metas != null) {
            signParams.put("app_key", metas.get("app_key"));
            signParams.put("timestamp", metas.get("timestamp"));
        }
        if (params != null) {
            for (Map.Entry<String, Object> entry : params.entrySet()) {
                signParams.put(entry.getKey(), entry.getValue());
            }
        }

        List<String> signList = new ArrayList<>();
        for (Map.Entry<String, Object> entry : signParams.entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();
            signList.add(key + "=" + JSON.toJSONString(value));
        }

        Collections.sort(signList);

        StringBuilder signSource = new StringBuilder();
        signSource.append(action);
        signSource.append(token != null ? token : "");
        for (String item : signList) {
            signSource.append(item);
        }
        signSource.append(secret);

        return DigestUtils.md5Hex(signSource.toString()).toUpperCase();
    }

    public static String generateId() {
        return UUID.randomUUID().toString();
    }
}
