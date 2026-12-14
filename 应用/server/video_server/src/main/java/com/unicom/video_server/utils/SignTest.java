package com.unicom.video_server.utils;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import org.apache.commons.codec.digest.DigestUtils;
import org.apache.commons.codec.digest.HmacAlgorithms;
import org.apache.commons.codec.digest.HmacUtils;
import org.apache.commons.lang3.StringUtils; // 需要引入 commons-lang3
import org.junit.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class SignTest {

    @Test
    public void testShopOpenSync() {
        // 模拟配置信息
        String ak = "9679qvl7CP";
        String sk = "7beb5a1fa75947a1af6d0e5f9f4ed8d3";
        // 当前时间戳
        String requestTime = String.valueOf(System.currentTimeMillis());
        // 请求路径 (URI)
        String uri = "/openApi/play";
        // 随机字符串 (Nonce)
        String nonce = UUID.randomUUID().toString().replaceAll("-", "");

        // 构建业务数据
        JSONObject dataJson = new JSONObject();
        dataJson.put("licenseNo", "123456789123456789");

        // 构建请求体
        Map<String, Object> bodyMap = new HashMap<>();
        bodyMap.put("data", dataJson);

        // 将 Body 转为 JSON 字符串
        String bodyJsonStr = JSON.toJSONString(bodyMap);

        // 生成签名
        String sign = generateSign(ak, requestTime, uri, nonce, sk, bodyJsonStr);

        System.out.println("生成的签名: " + sign);
    }

    /**
     * 生成签名逻辑
     * @param ak AccessKey
     * @param requestTime 时间戳
     * @param uri 请求路径
     * @param nonce 随机数
     * @param sk SecretKey
     * @param params 请求体 JSON 字符串
     * @return 签名字符串
     */
    private static String generateSign(String ak, String requestTime,
                                       String uri, String nonce, String sk, String params) {
        StringBuilder sb = new StringBuilder(1024);
        // 拼接基础字符串: ak|time|uri|nonce
        sb.append(ak);
        sb.append("|");
        sb.append(requestTime);
        sb.append("|");
        sb.append(uri);

        if (StringUtils.isNotBlank(nonce)) {
            sb.append("|");
            sb.append(nonce);
        }

        // 第一步：根据拼接字符串和 SK 做一次 HMAC-SHA256 加密，生成中间密钥 (kDate)
        HmacUtils hmac = new HmacUtils(HmacAlgorithms.HMAC_SHA_256, sb.toString());
        byte[] kDate = hmac.hmac(sk);

        // 第二步：对原始请求体 (params) 做一次 SHA256 摘要，作为数据源 (messageType)
        byte[] messageType = DigestUtils.sha256(params);

        // 第三步：用中间密钥 (kDate) 再对数据源 (messageType) 做一次 HMAC-SHA256 加密
        hmac = new HmacUtils(HmacAlgorithms.HMAC_SHA_256, kDate);

        // 返回十六进制字符串
        return hmac.hmacHex(messageType);
    }
}
