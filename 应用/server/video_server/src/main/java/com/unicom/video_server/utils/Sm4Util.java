package com.unicom.video_server.utils;

import com.alibaba.google.common.base.Charsets;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.springframework.lang.Nullable;
import org.springframework.util.Base64Utils;
import reactor.core.Exceptions;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.Security;
import java.util.Objects;

/**
 * SM4加解密处理工具（专门使用BASE64方式）
 * SM4是中国国家密码管理局发布的分组密码算法，分组长度为128位，密钥长度为128位
 *
 * @author caiguangzhou
 */
public class Sm4Util {
    /**
     * SM4算法名称
     */
    public static final String SM4_ALGORITHM = "SM4";

    /**
     * SM4/CBC/PKCS5Padding
     */
    public static final String SM4_CBC_PKCS5PADDING = "SM4/CBC/PKCS5Padding";

    /**
     * SM4/ECB/PKCS5Padding
     */
    public static final String SM4_ECB_PKCS5PADDING = "SM4/ECB/PKCS5Padding";

    // 静态块中注册BouncyCastle提供者
    static {
        if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
            Security.addProvider(new BouncyCastleProvider());
        }
    }

    /**
     * SM4加密（默认使用CBC模式和PKCS5填充）
     *
     * @param data     字符串内容
     * @param password 密钥
     * @return sm4 base64
     */
    @Nullable
    public static String encrypt(@Nullable String data, String password) {
        return encryptToBase64(data, password);
    }

    /**
     * SM4加密（默认使用CBC模式和PKCS5填充）
     *
     * @param data     byte array
     * @param password 密钥
     * @return sm4 base64
     */
    public static String encrypt(byte[] data, String password) {
        return encryptToBase64(data, password);
    }

    /**
     * SM4加密（默认使用CBC模式和PKCS5填充）
     *
     * @param data     byte array
     * @param password 密钥
     * @return sm4 base64
     */
    public static String encryptToBase64(byte[] data, String password) {
        return Base64Utils.encodeToString(encryptData(data, password));
    }

    /**
     * SM4加密（默认使用CBC模式和PKCS5填充）
     *
     * @param data     字符串内容
     * @param password 密钥
     * @return sm4 base64
     */
    @Nullable
    public static String encryptToBase64(@Nullable String data, String password) {
        if (data != null) {
            byte[] dataBytes = data.getBytes(Charsets.UTF_8);
            return encryptToBase64(dataBytes, password);
        }
        return null;
    }

    /**
     * SM4解密（默认使用CBC模式和PKCS5填充）
     *
     * @param data     字符串内容(base64格式)
     * @param password 密钥
     * @return 解密后的字符串
     */
    @Nullable
    public static String decrypt(@Nullable String data, String password) {
        return decryptFormBase64(data, password);
    }

    /**
     * SM4解密（默认使用CBC模式和PKCS5填充）
     *
     * @param data     字符串内容(base64格式)
     * @param password 密钥
     * @return des context
     */
    @Nullable
    public static String decryptFormBase64(@Nullable String data, String password) {
        if (StringUtils.isBlank(data)) {
            return null;
        }
        byte[] dataBytes = Base64Utils.decodeFromString(data);
        return new String(decryptData(dataBytes, password), Charsets.UTF_8);
    }

    /**
     * SM4加密（CBC模式）
     *
     * @param data   内容
     * @param sm4Key 密钥
     * @param iv     初始化向量
     * @return byte array
     */
    public static byte[] encrypt(byte[] data, byte[] sm4Key, byte[] iv) {
        return sm4(data, sm4Key, iv, Cipher.ENCRYPT_MODE, SM4_CBC_PKCS5PADDING);
    }

    /**
     * SM4加密（CBC模式）
     *
     * @param data   内容
     * @param sm4Key 密钥
     * @param iv     初始化向量
     * @return byte array
     */
    public static byte[] encrypt(byte[] data, String sm4Key, String iv) {
        return encrypt(data, Objects.requireNonNull(sm4Key).getBytes(Charsets.UTF_8),
                      Objects.requireNonNull(iv).getBytes(Charsets.UTF_8));
    }

    /**
     * SM4加密（ECB模式）
     *
     * @param data   内容
     * @param sm4Key 密钥
     * @return byte array
     */
    public static byte[] encrypt(byte[] data, byte[] sm4Key) {
        return sm4(data, sm4Key, null, Cipher.ENCRYPT_MODE, SM4_ECB_PKCS5PADDING);
    }

    /**
     * SM4解密（CBC模式）
     *
     * @param data   内容
     * @param sm4Key 密钥
     * @param iv     初始化向量
     * @return byte array
     */
    public static byte[] decrypt(byte[] data, byte[] sm4Key, byte[] iv) {
        return sm4(data, sm4Key, iv, Cipher.DECRYPT_MODE, SM4_CBC_PKCS5PADDING);
    }

    /**
     * SM4解密（CBC模式）
     *
     * @param data   内容
     * @param sm4Key 密钥
     * @param iv     初始化向量
     * @return byte array
     */
    public static byte[] decrypt(byte[] data, String sm4Key, String iv) {
        return decrypt(data, Objects.requireNonNull(sm4Key).getBytes(Charsets.UTF_8),
                      Objects.requireNonNull(iv).getBytes(Charsets.UTF_8));
    }

    /**
     * SM4解密（ECB模式）
     *
     * @param data   内容
     * @param sm4Key 密钥
     * @return byte array
     */
    public static byte[] decrypt(byte[] data, byte[] sm4Key) {
        return sm4(data, sm4Key, null, Cipher.DECRYPT_MODE, SM4_ECB_PKCS5PADDING);
    }

    /**
     * SM4解密（ECB模式）
     *
     * @param data   内容
     * @param sm4Key 密钥
     * @return byte array
     */
    public static byte[] decrypt(byte[] data, String sm4Key) {
        return decrypt(data, Objects.requireNonNull(sm4Key).getBytes(Charsets.UTF_8));
    }

    /**
     * SM4加密公共方法
     *
     * @param data   byte数组
     * @param sm4Key 密钥
     * @return 加密后的byte数组
     */
    private static byte[] encryptData(byte[] data, String sm4Key) {
        return encrypt(data, Objects.requireNonNull(sm4Key).getBytes(Charsets.UTF_8));
    }

    /**
     * SM4解密公共方法
     *
     * @param data   byte数组
     * @param sm4Key 密钥
     * @return 解密后的byte数组
     */
    private static byte[] decryptData(byte[] data, String sm4Key) {
        return decrypt(data, Objects.requireNonNull(sm4Key).getBytes(Charsets.UTF_8));
    }

    /**
     * SM4加密/解密公共方法
     *
     * @param data    byte数组
     * @param sm4Key  密钥
     * @param iv      初始化向量（ECB模式传null）
     * @param mode    加密：{@link Cipher#ENCRYPT_MODE}，解密：{@link Cipher#DECRYPT_MODE}
     * @param pattern 模式和填充方式
     * @return sm4
     */
    private static byte[] sm4(byte[] data, byte[] sm4Key, byte[] iv, int mode, String pattern) {
        try {
            Cipher cipher;
            // 尝试使用BouncyCastle提供者
            try {
                cipher = Cipher.getInstance(pattern, "BC");
            } catch (java.security.NoSuchProviderException e) {
                // 如果BC提供者不可用，则使用默认提供者
                cipher = Cipher.getInstance(pattern);
            }

            SecretKeySpec secretKeySpec = new SecretKeySpec(sm4Key, SM4_ALGORITHM);

            if (iv != null) {
                // CBC模式
                IvParameterSpec ivParameterSpec = new IvParameterSpec(iv);
                cipher.init(mode, secretKeySpec, ivParameterSpec);
            } else {
                // ECB模式
                cipher.init(mode, secretKeySpec);
            }

            return cipher.doFinal(data);
        } catch (Exception e) {
//            throw Exception.unchecked(e);
            return null;
        }
    }

	/**
	 * 从本地JSON文件读取数据
	 * @param filePath JSON文件路径
	 * @return 文件内容字符串
	 */
	private static String readJsonFile(String filePath) {
		try {
			java.nio.file.Path path = java.nio.file.Paths.get(filePath);
			byte[] bytes = java.nio.file.Files.readAllBytes(path);
			return new String(bytes, java.nio.charset.StandardCharsets.UTF_8);
		} catch (java.io.IOException e) {
			System.err.println("读取JSON文件失败: " + e.getMessage());
			return ""; // 如果读取失败，返回空字符串
		}
	}
}
