package com.unicom.utils;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.binary.Base64;

import javax.crypto.Cipher;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.SecureRandom;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.HashMap;
import java.util.Map;


@Slf4j
public class RSAEncrypt {

    public static final String PUBLIC_KEY = "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEApCVOD1UphWDsy0MNr2DyYGqVIbYyag2qJdvNLNlu8tN8U1QO72qbU1x9Ws/zzidwKe+x81pEuIqyFox6MYhxm+/iRvcvvhU+L9Pu0XurqT26FN+lv2RTKPUmrrvaYXEMC2FPsgGmQhUSb8qqd+gva+cQBpRQLz1NtPh5zEPTdFmWSnmMyRRTvbu8u5cAlHqKRdak2yka7eiQoAS/4uA2oSYsjAyb37TYDPw+KArCQbiSRk6FQOjnyJI1ApYT/kWWXgMB/u98x8Q2kay4ViTCAK9p0Ic2q8AejswgZAn8v65YIRXGSy1l8wl6/JOFCjlw2kP/pg4UAzTQijZVBhUmswIDAQAB";

    public static final String PRIVATE_KEY = "MIIEvQIBADANBgkqhkiG9w0BAQEFAASCBKcwggSjAgEAAoIBAQDB/x0HyviIFkjs0LN/on6dA4KoQ7HEnCS0Ye24sERX+pM731KJYIDuaBW/IhHZvg5DVahlxMtesE7ed7prERsv9NIuNljcLcBEL+kkqjKVVZdrYNTRVwQtAd1FkkH8c/KfSIkv92VxQdHkd252kVI4h8hicRSnDNcLGV3pgxnJfpuwpnzZ4lJlJRo3vvP2RRABbx/6mgDGUhvnSj+mv2kVUh1R7CwkUApwfU4ZF6zx3ebYt97miZ7y6y25x7Sl9HMllVcPa7sfHfYums+GVihzmeLN8rGlhGuuk0Bsg/5dXjJiYSQdqVkVJKBqOorgfcHPNIdJlLrw1hVtOCDpcF3VAgMBAAECggEAWzHqG7e2jYKsVWbmeqGQk48K5L6t2pbsSj+e2KtD9Xe9ru+UhS/wbCJR1r/VVF6bpdumhfC1CZYn/TybTamE9k5IX6D8tMRtFaDQIIRBsyHBRKEIakBVnjK6KfJPQrXe4DHhC8No1Iz0dkoOi35VAG4ULPKrmrvWe0k5dIREowsn71Y0IkVqQ+q+1B0R5qHejoQDqHI/VS5ZpzQgOwyqVdYTXBixuaH8qGtdha2uqANX2+Lcdw0jA/o5OgqmxIi9SznZSVVc8nazi/Km2ONj2vbPwmCOG+2jPajwNNDUO6R2ro+AaIVptabjLDPBqhTs5jn28JIFhMDv8nX5VwQIAQKBgQDfQHnhB/BMhIPQXodnY9E8gWAcwuKsIFSVJVR0IrR208ugpUBswyJ/ZgeeDPz692+FlPfALjfSL28CxtUNWL/G+gqfJZguC7kFODpFsz+9zUMAUWGOfzaIWnOERcnbEsFtyqhJZxJ5R0WjkUDhy+6VSqQaltaWuj77bcUhtxTRFQKBgQDedAubjN0cmeyVTvsBeRf6t8+TgCBMaPwB01QyKXYgs7plH7Ujijq4OYZS58gYgPZkMi2ae50IpkIoQSh+F9RVUbTTrIvnaxzUwSUE17jpXf23qn/ZdOodM7cefQExNtz29N7SIzrJPkcEIl+4HzUKY6r44CNVjH2JHi2ycREJwQKBgGfDE+KfSfSGcq1aAhzvq8QvbXhwq+HMdQONAh+oMbA46B+WLsdeOp5z0X6IEtyiPFcd0bikwpUSLspfl45IfXoBpQYq9vwPvsLKS2sx0KJq0IVJTcppHfNp9t63gQYtRXG+C1FycoejtJ49WKaZnh4NPxCMotgTYEqDzmfJLAexAoGBAIhNWn9pBGJt/gRObIYuiH7a+ZlLPH8VJLSJpGFH/lVzSpaDox2vqOMQfDl4Q6af/ljOVhr9+u490PORWRpJx5Svh7jbVK3rd7L01ZXuCCMVsExFcCjx9jEGawGHXp+lGidHSvA/HdoJCsKBvVy34mwHPc9Yps3YU2Mc1qsrlGEBAoGAKNSdFiNKp5ligwxg5OBkaJion3tJsbMnZYneob9yNdzBRuuhOtUXO9dBfbbgEZBF+sQ+Q7vAmxjcBarST8TOyttC5tc5zhxnC280F9FanLHIpZgg4SPfVqNWzL7VvaQYVIbQhD+7eIGS2Q2sMjAFm+HA+BfoR83HFHr+LUJn2G0=\n";

    public static final String FONT_PUBLIC_KEY ="MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEAwf8dB8r4iBZI7NCzf6J+nQOCqEOxxJwktGHtuLBEV/qTO99SiWCA7mgVvyIR2b4OQ1WoZcTLXrBO3ne6axEbL/TSLjZY3C3ARC/pJKoylVWXa2DU0VcELQHdRZJB/HPyn0iJL/dlcUHR5HdudpFSOIfIYnEUpwzXCxld6YMZyX6bsKZ82eJSZSUaN77z9kUQAW8f+poAxlIb50o/pr9pFVIdUewsJFAKcH1OGRes8d3m2Lfe5ome8ustuce0pfRzJZVXD2u7Hx32LprPhlYoc5nizfKxpYRrrpNAbIP+XV4yYmEkHalZFSSgajqK4H3BzzSHSZS68NYVbTgg6XBd1QIDAQAB";
    public static final String FOUNT_PRIVATE_KEY = "MIIEvQIBADANBgkqhkiG9w0BAQEFAASCBKcwggSjAgEAAoIBAQCkJU4PVSmFYOzLQw2vYPJgapUhtjJqDaol280s2W7y03xTVA7vaptTXH1az/POJ3Ap77HzWkS4irIWjHoxiHGb7+JG9y++FT4v0+7Re6upPboU36W/ZFMo9Sauu9phcQwLYU+yAaZCFRJvyqp36C9r5xAGlFAvPU20+HnMQ9N0WZZKeYzJFFO9u7y7lwCUeopF1qTbKRrt6JCgBL/i4DahJiyMDJvftNgM/D4oCsJBuJJGToVA6OfIkjUClhP+RZZeAwH+73zHxDaRrLhWJMIAr2nQhzarwB6OzCBkCfy/rlghFcZLLWXzCXr8k4UKOXDaQ/+mDhQDNNCKNlUGFSazAgMBAAECggEAcKkeE437Co2E2Nmz6dxbXuuoYdQAdCPe1U8wWoj+CnI3EaZO/eooo6WGcC7sgmE1LcNTWtho9FRVeP5/28FvYHzbzKNZxFgmL4OBlYwRPP6d2jfKNjuwjBr+qs1KTLjfcGwg2+cf6pk15z6tk9Drw1569FkVU+b6j6w/RICFAIRkeFB7umEPPLLkexBDI1zi+rSD4zo9TEIZSQ3VbJwdQls7akrq7nvBhr0mA7w41kFeVGsCLogCMG/WNH29FH98bAihczEdeabD315OJ7jzz2qdCXe0vjPJkokMdGDfP2ixBxRFwE3aOw/QUjLS1G8Tjs6w+bJ3UvVTYwdydTYQwQKBgQDraZZEgPgpa4Ih0wlKZEKdEmxtsHOUptjVTO5Swi+2foHU//tjEKy2P42HiIPHjckliY/ewuWPYhW5R5vlg85+4Yzb72NoVFN5mqvBLXIvZj5tDNq/OABapOCHhHPyRsQ8k4nBWrvLI+A3T+lu2TVduUSQDQQYYNX/sK4xWv8T4QKBgQCygDLf9JSD+7GiKMxfJGXDJP78+Y7wtSVWpoKHlvUGQO2f1b6uCSFYKycfv2cgqTwFQPULWDRpWicwocVXIUMqM65UkiumBi12zrsuemmaAWxBXGx6bGvfCV9eliBxoY5sk1DzSYmaE1ZAeF86nUDhaocid5sX/GFRafvBUaxNEwKBgQDJXQW2DwM2mskzGYrm4R/Br1Kj+LzEuHrc6PMqQwQA+/EeOt/S+x5gvbfX6MOf2/3kZ+hySQ+HOAUQ+Nm21qm5CkEsl3XWddr5N34WvULgnHplWQt7aPGUl1efU4LCCBovHpxEkdH0jvlpFqe7s3vccW7eMOQB3kLudThq60UowQKBgAdlDjZ+8GQjWjGIlSbf4CNcdf/O6uAH8RsM3N13IIF40R9NAJA/KpV3fDBxgnk06ZqiHUSyC8HNjVATc5RveVPXPkKcp5hCK0H/wHtlcNiDdJOkm43azgE4Zy4I9CEg+0B+Pd1GT6AFaw5SrkdEWnq8KgsAf3lX6EQyKs7Qbl3nAoGAFcicktSZFpumFAndhCyAl++LuD1G55YskDczG6NaAwEuErmo3NmDgskHT5/rQR+OzlVZGmeRD7mXjwrTqsWwuOS5hMppWiTr1qMVsIHAnOlYQgj+MdspO349j2MVpHgUiQkGpkHl/Sv4VP1sMJbkRmyRSBGDfEj7+wqJMyxTYVQ=";

    /**
     * 随机生成密钥对
     */
    public static Map<Integer, String> genKeyPair() {

        Map<Integer, String> keyMap = new HashMap<Integer, String>(); // 用于封装随机产生的公钥与私钥

        try {
            // KeyPairGenerator类用于生成公钥和私钥对，基于RSA算法生成对象
            KeyPairGenerator keyPairGen = KeyPairGenerator.getInstance("RSA");

            // 初始化密钥对生成器，密钥大小为96-1024位
            keyPairGen.initialize(2048, new SecureRandom());

            // 生成一个密钥对，保存在keyPair中
            KeyPair keyPair = keyPairGen.generateKeyPair();
            RSAPrivateKey privateKey = (RSAPrivateKey) keyPair.getPrivate(); // 得到私钥
            RSAPublicKey publicKey = (RSAPublicKey) keyPair.getPublic(); // 得到公钥

            // 得到公钥字符串
            String publicKeyString = new String(Base64.encodeBase64(publicKey.getEncoded()));
            // 得到私钥字符串
            String privateKeyString = new String(Base64.encodeBase64((privateKey.getEncoded())));

            // 将公钥和私钥保存到Map
            keyMap.put(0, publicKeyString); // 0表示公钥
            keyMap.put(1, privateKeyString); // 1表示私钥
        } catch (Exception e) {
            log.info("生成公钥私钥异常：" + e.getMessage());
            return new HashMap<>();
        }

        return keyMap;
    }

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
        return decrypt(str, PRIVATE_KEY);
    }

    public static String encrypt(String str) {
        return encrypt(str, PUBLIC_KEY);
    }
    public static void main(String[] args) {
        try {
            // 测试1：使用默认公钥加密，默认私钥解密
            String originalData = "测试RSA加密解密功能：Hello, World! 123456";
            System.out.println("原始数据：" + originalData);

            // 加密
            String encryptedData = encrypt(originalData,FONT_PUBLIC_KEY);
            System.out.println("加密后：" + encryptedData);

            // 解密
            String decryptedData = decrypt(encryptedData);
            System.out.println("解密后：" + decryptedData);

            // 验证结果
            if (originalData.equals(decryptedData)) {
                System.out.println("测试1成功：加密解密结果一致");
            } else {
                System.out.println("测试1失败：加密解密结果不一致");
            }

            // 测试2：使用随机生成的密钥对进行加密解密
            System.out.println("\n--- 使用随机生成的密钥对测试 ---");
            Map<Integer, String> keyMap = genKeyPair();
            if (keyMap.isEmpty()) {
                System.out.println("密钥对生成失败，无法进行测试2");
                return;
            }

            String publicKey = keyMap.get(0);
            String privateKey = keyMap.get(1);
            System.out.println("生成的公钥：" + publicKey);
            System.out.println("生成的私钥：" + privateKey);

            String testData = "使用随机密钥对测试：RSA Encryption Test";
            String encrypted = encrypt(testData, publicKey);
            System.out.println("随机密钥加密后：" + encrypted);

            String decrypted = decrypt(encrypted, privateKey);
            System.out.println("随机密钥解密后：" + decrypted);

            if (testData.equals(decrypted)) {
                System.out.println("测试2成功：随机密钥对加密解密结果一致");
            } else {
                System.out.println("测试2失败：随机密钥对加密解密结果不一致");
            }

        } catch (Exception e) {
            log.error("测试过程中发生异常", e);
        }
    }
}
