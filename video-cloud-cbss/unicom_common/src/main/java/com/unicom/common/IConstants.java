package com.unicom.common;

/**
 * @author pengyang
 */
public class IConstants {
    // 失败,无弹窗
    public static final int RESULT_INT_NO_ALERT = 505;
    // 返回码,成功
    public static final int RESULT_INT_SUCCESS = 200;
    // 返回码,失败
    public static final int RESULT_INT_ERROR = 500;

    public static final String LOGIN_ERROR_MESSAGE = "手机号或密码错误";

    public static final String SEND_MESSAGE_ERROR = "短信发送失败";

    public static final String NULL_PARAM = "必填参数为空";

    public static final String PHONE_EXIST = "该手机号码已注册";

    public static final String USERNAME_EXIST = "用户名已存在";

    public static final String NO_PERMISSION = "权限不足";

    public static final String ERROR_PHONE_CODE = "验证码错误";

    public static final String USER_NOT_EXIST = "号码非内部账号，无权查看";

    /**
     * session中存放用户信息的key值
     */
    public static final String SESSION_USER_INFO = "userInfo";

    public static final String SESSION_PRIVATE_KEY = "privateKey";
    public static final String SESSION_AES_IV = "IV";
    public static final String SESSION_USER_PERMISSION = "userPermission";
    public static final String ROLE_ADMIN = "1";

    public static final String SUPER_ROLE_ADMIN = "admin";

    public static final String CACHE_REDIS = "redis";

    public static final String CACHE_LOCAL = "local";

    public static final String SESSION_TYPE_TOKEN = "token";
    public static final String SESSION_TYPE_SESSION = "session";

    public static final String PHONE_REGEX = "^1(3\\d|4[01456879]|5[0-35-9]|6[2567]|7[0-8]|8\\d|9[0-35-9])\\d{8}$";
}
