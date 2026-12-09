package com.unicom.video_server.utils.meituan;


import cn.hutool.crypto.asymmetric.KeyType;
import cn.hutool.crypto.asymmetric.RSA;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.unicom.utils.RSAEncrypt;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.binary.Base64;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.KeyFactory;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;






@Slf4j
public class MeiTuanRSAUtil {
    // 测试公钥
    private static final String publicKey = "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEAxbiGAJMo/DtOpFtw+2S5UDcTGAd6blLsGOpSbMuiq3NqBcrjqJbaUDy99EUY3s9AsJFbK5HXB/Up3FAQbBcjZI8/ZeCCibmRfpZGnFTfB+XXXcBxB2sdmT/a6aZNYUltqsDIPpUF0ssMMVBrev2A2l6u02oNnruT8zkXqRjIeZEUDU/UeggIVXkTXFcyh1Y1z+hjF6OAgElhm8r8jSvkYKlj/MAn4bcbrebw/e9H1AbmxhxlhZJ+qr/tqHxYVLp6wPvAvh9KAA42nGYPqPmypaULI2KzGkpl2PEZGkYQ4g+uxOyZSCRKBHU8nv/FSCRzIONhP+jUY+Hy94pq90onKQIDAQAB";
    // 测试私钥
    private static final String privateKey = "MIIEvgIBADANBgkqhkiG9w0BAQEFAASCBKgwggSkAgEAAoIBAQDFuIYAkyj8O06kW3D7ZLlQNxMYB3puUuwY6lJsy6Krc2oFyuOoltpQPL30RRjez0CwkVsrkdcH9SncUBBsFyNkjz9l4IKJuZF+lkacVN8H5dddwHEHax2ZP9rppk1hSW2qwMg+lQXSywwxUGt6/YDaXq7Tag2eu5PzORepGMh5kRQNT9R6CAhVeRNcVzKHVjXP6GMXo4CASWGbyvyNK+RgqWP8wCfhtxut5vD970fUBubGHGWFkn6qv+2ofFhUunrA+8C+H0oADjacZg+o+bKlpQsjYrMaSmXY8RkaRhDiD67E7JlIJEoEdTye/8VIJHMg42E/6NRj4fL3imr3SicpAgMBAAECggEAXFL/b4FH4A+pdyGjrh+oUIaHCe9kAeQCjtfLyTWFLd3kofPNPknCgzj50ff51wCbylb1ZXDiIbse4tsX8AEV67zf86hUDA90mtF9Az62Li/q0sIrhTVFSuwAQp3+//CTnuoKFv7rCzT46oYMyg9ZfZ48sEeTOI2KVkZQgAssgWakDfxzV3XtjXU32OrtSlgf+j8+rEkCsyodZiMejvilHZTgQwH70jq44ox4c5LsYeajArBau8vaF4eWCnSNrFBdq1w+NS/BQrCcbGao87ACuZBWMcRjzQtMVSAjM3oXCTRGpETc51hB6KGM9B1Ef965Y9bLpLnP0tH8N3/9f32oAQKBgQD3kOzGMiDXS6aV4QHdslAOl8N89njdn2rFcibzWfEM+WhUk2J6l+mMufxSzzHbNPETUbtCAZUxKTS1b+HRF8tf0chrXSizDuyPZTetG7ATj+cfH+heU0VWnKaZtTqwZMvUC6J2eXX/+5ZBHFFOqJc1ba7AbEVP0RqmSfOhioo8qQKBgQDMdOMi/pghIeQ/W9KPh8P2gzBaGHgXm9BvJ4L4RIUCSGcB3Enk3d3+30JYtyK/SDWw2A0Jg7M8YPRk009BNjl9t1Hnj8secShaXKZAM0zyitl60/UFz+lTKNiBzqOoVn0PCW9V87rpGtx+Nx9s7TCTFwmZwOeXaDd0fDskpWymgQKBgQDActa9E8bX1qU/KdULhEwbq/p5sBgxIHYd2ylQT4DFdzSVWqVZa7JQhVwS+6JkJ3mobQbGvvg9aSziRoEiy/57FFdaruaum1Fl/2cSmM19x4YBegpnGRBzzf7syic/bHvO8ORweOc0AV3Ca8MBBKnXDNamGwSekYzH7AEKeOoRUQKBgELuKMT17zs5awzKtF1EJoR2Yce8puOjoFIi7x7y30/l/8J+KLqBXwDmeUOtf/R6YQkpUOtCb9ReMOMowZMpexyKfId/bRDkHj+mgM4XfSMRDSzGYjmq3Eja4DVuPekHlxzrC8VpalCQ+Ilg5iq0Yuhj7EKnAalw9mZtnLbcaHsBAoGBAI0Gp8lv8S3wUgVgp9GkAPwYzcZWLbb9snA1C19/AojDYa+VfgsNObOfeRTsSMHNPlnFsCr5TH/szdyAUobFoAoP68qG0g5SJv2jxhQLHzexDta9NSiCpAcpPQ8a26xBCNp3+SFp/9rW0FfdZ2FYINM/4c5r3EdIKr+XEoVwrbgj";
    private static final  String appId = "foodsafety_hunanUnicom";
    private static final  String appSecret="7deb4a1fa75947a1af6d0e5f9f4ed8d3";
    private static final  String version="v1.0";
    /**
     * RSA公钥加密
     *
     * @param str       需要加密的字符串
     * @param publicKey 公钥
     * @return 公钥加密后的内容
     */
    public static String encrypt(String str, String publicKey) {
        String outStr = null;
        try {
            // base64编码的公钥
            byte[] decoded = Base64.decodeBase64(publicKey);
            RSAPublicKey pubKey = (RSAPublicKey) KeyFactory.getInstance("RSA")
                    .generatePublic(new X509EncodedKeySpec(decoded));
            // RSA加密
            Cipher cipher = Cipher.getInstance("RSA");
            cipher.init(Cipher.ENCRYPT_MODE, pubKey);
            outStr = Base64.encodeBase64String(cipher.doFinal(str.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            log.info("使用公钥加密【" + str + "】异常：" + e.getMessage());
        }
        return outStr;
    }

    /**
     * RSA私钥解密
     *
     * @param str        加密字符串
     * @param privateKey 私钥
     * @return 私钥解密后的内容
     */
    public static String decrypt(String str, String privateKey) {
        String outStr = null;
        try {
            // 64位解码加密后的字符串
            byte[] inputByte = Base64.decodeBase64(str.getBytes(StandardCharsets.UTF_8));
            // base64编码的私钥
            byte[] decoded = Base64.decodeBase64(privateKey);
            RSAPrivateKey priKey = (RSAPrivateKey) KeyFactory.getInstance("RSA")
                    .generatePrivate(new PKCS8EncodedKeySpec(decoded));
            // RSA解密
            Cipher cipher = Cipher.getInstance("RSA");
            cipher.init(Cipher.DECRYPT_MODE, priKey);
            outStr = new String(cipher.doFinal(inputByte));
        } catch (Exception e) {
            log.info("使用私钥解密异常：" + e.getMessage());
        }
        return outStr;

    }

    public static String decrypt(String str) {
        return decrypt(str, publicKey);
    }

    public static String encrypt(String str) {
        return encrypt(str, privateKey);
    }


    public static String toJsonForSignature(Object target) {
        if (target == null) {
            return null;
        }
        try {
            ObjectMapper signatureMapper = new ObjectMapper();
            // 忽略null值
            signatureMapper.setSerializationInclusion(JsonInclude.Include.NON_NULL);
            // 按字典序排序
            signatureMapper.configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, true);
            // 对所有属性按字母顺序排序
            signatureMapper.configure(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY, true);
            // 其他必要配置
            signatureMapper.configure(SerializationFeature.FAIL_ON_EMPTY_BEANS, false);
            signatureMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

            return signatureMapper.writeValueAsString(target);
        } catch (JsonProcessingException e) {
            log.error("Object : {} toJsonForSignature ERROR occurred", target, e);
        }
        return null;
    }




    public static String getSignature(String appId, String appSecret, String bodyStr, Long timestamp, String version) throws Exception {
        String signatureData = appId + timestamp + version + bodyStr;
        System.out.println("signatureData:"+signatureData);
        return HmacSHATool.encodeHmacSHA256(signatureData, appSecret);

    }

    /**
     * 本地公钥 RSA 解密
     *
     * @param encodeData 待解密字符串
     * @param publicKey  本地公钥
     * @return 明文
     */
    public static String RSADecByPublicKey(String encodeData, String publicKey) {
        RSA rsa1 = new RSA(null, publicKey);
        return rsa1.decryptStr(encodeData, KeyType.PublicKey);
    }

    /**
     * 本地 私钥 RSA 加密
     *
     * @param sourceData 待加密字符串
     * @param privateKey 本地私钥
     * @return 密文
     */
    public static String RSAEncByPrivateKey(String sourceData, String privateKey) {
        RSA rsa = new RSA(privateKey, null);
        return rsa.encryptHex(sourceData, KeyType.PrivateKey);
    }

    public static String bodyStr(String bodyStr) throws JsonProcessingException {
        ObjectMapper mapper = new ObjectMapper();
        BodyStr obj = mapper.readValue(bodyStr, BodyStr.class);
        System.out.println("bodyStr：" + bodyStr);
        bodyStr=toJsonForSignature(obj);
        return bodyStr;
    }



    //生成签名
    public static void main(String[] args) throws Exception {
        //上面是正式环境生成getSignature(appId,appSecret,bodyStr,timestamp,version);
        String bodyStr = "{\n" +
                "    \"syncMode\": 2,\n" +
                "    \"sociallyUniformNum\": \"92430121MAETWMWFX0\",\n" +
                "    \"deviceCode\": \"43012105991327172537\",\n" +
                "    \"channelNo\":\"43012105991327172537\",\n" +
                "    \"deviceDesc\": \"长沙县榔梨街道华英咖啡店\"\n" +
                "}";
        ObjectMapper mapper = new ObjectMapper();
        BodyStr obj = mapper.readValue(bodyStr, BodyStr.class);
        System.out.println("bodyStr：" + bodyStr);
        bodyStr=toJsonForSignature(obj);
        System.out.println("json: " );

        long timestamp = System.currentTimeMillis();

        System.out.println("appId:"+"foodsafety_hunanUnicom");
        System.out.println("appSecret:"+"7deb4a1fa75947a1af6d0e5f9f4ed8d3");
        System.out.println("bodyStr：" + bodyStr);
        System.out.println("timestamp：" + timestamp);
        System.out.println("version：" + version);
        //签名
        String signature=getSignature("foodsafety_hunanUnicom","7deb4a1fa75947a1af6d0e5f9f4ed8d3",bodyStr,timestamp,version);
        System.out.println("signature：" + signature);



        //下面是测试环境
//        String bodyStr = "{\n" +
//                "    \"syncMode\": 2,\n" +
//                "    \"sociallyUniformNum\": \"92220211MA14WM9876\",\n" +
//                "    \"deviceCode\": \"43068104991327248141\",\n" +
//                "    \"deviceDesc\": \"测试商户\"\n" +
//                "}";
//        ObjectMapper mapper = new ObjectMapper();
//        BodyStr obj = mapper.readValue(bodyStr, BodyStr.class);
//        System.out.println("bodyStr：" + bodyStr);
//        bodyStr=toJsonForSignature(obj);
//        System.out.println("json: " );
//
//        long timestamp = System.currentTimeMillis();
//
//        System.out.println("appId:"+appId);
//        System.out.println("appSecret:"+appSecret);
//        System.out.println("bodyStr：" + bodyStr);
//        System.out.println("timestamp：" + timestamp);
//        System.out.println("version：" + version);
//        //签名
//        String signature=getSignature(appId,appSecret,bodyStr,timestamp,version);
//        System.out.println("signature：" + signature);
//
//        //收到请求解密
//        String data = "{\"deviceCode\":\"43010205901317000011\",\"channelNo\":\"43010205901317000011\",\"protocol\":\"hls\"}";
//        System.out.println("原始值：" + data);
//        String encryptString = RSAEncByPrivateKey(data, privateKey);
//        System.out.println("加密后：" + encryptString);
//        String decryptString = RSADecByPublicKey(encryptString, publicKey);
//        System.out.println("解密后：" + decryptString);
//         原始值：{"deviceCode":"12345","channelNo":"1","protocol":"flv"}
//         加密后：8d3f6ff1a21310a36e86aa4fb6a3de79ac7ada64fbc7c4add6e562d7236fa76bf12099e2591edd975ce53e4c50c5dc1131c64fd319c1594f5c13e3393ccb9cc72169ca9a77c06704e2dc8c4baeff02e45354b247634b88614401d4ae40efa8c8afdd70eb2f65747a5bfd276857ca150c31bba9518e9aeaf25ae2d50cd23f3fb60bbc482dce8af31ba13d24305085a3d87152f9b4c8ac4cf5078fd3eedbd1ac05ee23ecfa02ce3737d131b1d893325433673b4f07a211329de44adb960db2298db78d4381beeaa52921531dfe1731bab0ed19a299ccaf19dba8ffb01455d81ac62655940530ee40417224edc5dee11eb6a8ee99a008cdd6e07ecfa29ba0f1977b
//         解密后：{"deviceCode":"12345","channelNo":"1","protocol":"flv"}

    }

}