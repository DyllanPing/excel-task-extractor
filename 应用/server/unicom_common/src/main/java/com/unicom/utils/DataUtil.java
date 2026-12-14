package com.unicom.utils;

import lombok.extern.slf4j.Slf4j;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/**
 * @author yan.yu
 * @version 1.0
 * @date 2022/2/28 17:17
 */

@Slf4j
public class DataUtil {

    private DataUtil() {

    }

    /**
     * 校验密码是否弱密码
     *
     * @param password
     * @return true or false
     */
    public static boolean passwordCheck(String password) {
        String regex = "^(?=.*[A-Z])(?=.*[a-z])(?=.*\\d)(?=.*[!@#$%^&*()\\-_=+{};:,<.>])[A-Za-z\\d!@#$%^&*()\\-_=+{};:,<.>]{8,20}$";
        return password.matches(regex);
    }

    public static boolean phoneCheck(String phone) {
        String regex = "^1(3\\d|4[01456879]|5[0-35-9]|6[2567]|7[0-8]|8\\d|9[0-35-9])\\d{8}$";
        return phone.matches(regex);
    }

    public static boolean containSpecialCharacters(String str) {
        String regex = "^[A-Za-z0-9一-龥]+$";
        return !str.matches(regex);
    }

    public static String getString(Map<String, Object> map, String key) {
        Object o = map.get(key);
        if (o == null) {
            return null;
        } else {
            return String.valueOf(o);
        }
    }


    /**
     * 获取文件后缀的方法
     *
     * @param file 要获取文件后缀的文件
     * @return 文件后缀
     * @author https://www.4spaces.org/
     */
    public static String getFileExtension(MultipartFile file) {
        String name = file.getOriginalFilename();
        if (name != null) {
            return name.substring(name.lastIndexOf(".") + 1);
        }
        return "";
    }

    public static String getFileRealName(MultipartFile file) {
        String name = file.getOriginalFilename();
        if (name != null) {
            return name.substring(0, name.lastIndexOf("."));
        }
        return "";
    }
}
