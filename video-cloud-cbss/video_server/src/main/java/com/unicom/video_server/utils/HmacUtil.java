package com.unicom.video_server.utils;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;

/**
 * @auth yangmao
 * @date 2024/8/28 10:45
 * @description
 */
@Slf4j
public class HmacUtil {

    private HmacUtil(){

    }
    public static String encrypt(String plainStr, String key) {
        SecretKeySpec secretKey = new
                SecretKeySpec(key.getBytes(StandardCharsets.UTF_8),
                "HmacSHA256");
        Mac mac = null;
        try {
            mac = Mac.getInstance(secretKey.getAlgorithm());
            mac.init(secretKey);
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            log.info("hmac-sha256加密失败" + e.getMessage());
            return null;
        }
        StringBuilder sb = new StringBuilder();
        byte[] digest = mac.doFinal(plainStr.getBytes(StandardCharsets.UTF_8));
        for (int n = 0; digest != null && n < digest.length; n++) {
            String str = Integer.toHexString(digest[n] & 0XFF);
            if (str.length() == 1)
                sb.append('0');
            sb.append(str);
        }
        return sb.toString();
    }

    public static boolean verifySign(String sign, String key, String str) {
        String encrypt = encrypt(str, key);
        return !StringUtils.isEmpty(encrypt) && encrypt.equals(sign);
    }

    public static void main(String[] args) {
        long time = System.currentTimeMillis();
        System.out.println(time);
        String id = "1846221732131620";
        String ser = "XXJIOT3TXT8DS8VJ";
        String key = "cTTRN9SEQSHF1620";
        System.out.println(encrypt(id + time + ser,key));
    }
}
