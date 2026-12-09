package com.unicom.video_server.utils.meituan;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import org.apache.commons.codec.digest.DigestUtils;
import org.apache.commons.codec.digest.HmacAlgorithms;
import org.apache.commons.codec.digest.HmacUtils;
import org.junit.Test;
import org.apache.commons.lang3.StringUtils;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class SignTest {

    @Test
    public void testShopOpenSync() {

        String ak = "7394826150372846";
        String sk = "3f8d9e2a1b4c7d6e5f0a9b8c7d6e5f4a";
        String requestTime = "1780486279098";
        String uri = "/APIGateway/api/play";
        String nonce = "d0f0c84700c7410395f58c2c3d325a2b";

        JSONObject dataJson = new JSONObject();
        dataJson.put("deviceSn", "B0A4F08250ED");

        Map<String, Object> bodyMap = new HashMap<>();
        bodyMap.put("data", dataJson);

        String sign = generateSign(ak, requestTime, uri, nonce, sk, JSON.toJSONString(bodyMap));
        System.out.println(sign);
    }

    /**
     * 生成签名
     */
    private static String generateSign(String ak, String requestTime,
                                       String uri, String nonce, String sk, String params) {
        StringBuilder sb = new StringBuilder(1024);
        sb.append(ak);
        sb.append("|");
        sb.append(requestTime);
        sb.append("|");
        sb.append(uri);

        if (StringUtils.isNotBlank(nonce)) {
            sb.append("|");
            sb.append(nonce);
        }

        // 第一步：根据拼接字符串 + sk 做HmacSHA256加密
        HmacUtils hmac = new HmacUtils(HmacAlgorithms.HMAC_SHA_256, sb.toString());
        byte[] kDate = hmac.hmac(sk);

        // 第二步：对请求参数做sha256
        byte[] messageType = DigestUtils.sha256(params);

        // 第三步：用加密后的sk 对参数摘要再做一次HmacSHA256，得到最终签名
        hmac = new HmacUtils(HmacAlgorithms.HMAC_SHA_256, kDate);
        return hmac.hmacHex(messageType);
    }
}