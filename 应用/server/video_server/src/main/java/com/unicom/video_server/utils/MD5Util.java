package com.unicom.video_server.utils;


import java.math.BigInteger;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * 功能描述: MD5加密工具类
 *
 * @version [视频云（商企版）v1.0]
 * @author Lil_Seven
 * @date 2024/8/8
 */

public class MD5Util {

    /**
     * MD5字符串
     */
    public static final String MD5 = "MD5";

    /**
     * UTF-8字符串
     */
    private static final String UTF8_ENCODE = "UTF-8";
    public static final String encode(String s) {
        return encode(s, UTF8_ENCODE);
    }

    public static final String encode(String s, String charset) {
        try {
            if (StringUtils.isEmpty(s)) {
                return null;
            }

            byte[] strTemp = s.getBytes(charset);

            MessageDigest mdTemp = MessageDigest.getInstance(MD5);
            mdTemp.update(strTemp);

            return StringUtils.byteToString(mdTemp.digest());
        } catch (Exception e) {
            e.printStackTrace();
        }

        return null;
    }

    public static String MD5(String plainText){
        byte[] myBytes = null;
        try {
            myBytes = MessageDigest.getInstance("MD5").digest(plainText.getBytes());
        }catch (NoSuchAlgorithmException e)
        {
            throw new RuntimeException("MD5算法不存在");
        }
        String mdCode = new BigInteger(1, myBytes).toString(16);

        if (mdCode.length()<32){
            int a = 32 - mdCode.length();
            for (int i = 0; i<a ; i++){
                mdCode = "0" + mdCode;
            }
        }
        return mdCode;
    }

//    public static void main(String[] args) {
//        String pushkey = "!@#$$%^&*()_+{}:\"<>?|";
//        System.out.println(MD5Util.MD5(pushkey));
//        System.out.println(MD5Util.encode(pushkey));
//    }
}
