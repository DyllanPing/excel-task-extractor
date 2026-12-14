package com.unicom.role_right_shiro.controller;

import com.unicom.common.CacheNames;
import com.unicom.common.IConstants;
import com.unicom.role_right_shiro.annotation.OperationLog;
import com.unicom.role_right_shiro.dto.LoginCaptchaDTO;
import com.unicom.role_right_shiro.dto.LoginPhoneDTO;
import com.unicom.role_right_shiro.dto.UserUpdatePasswordDTO;
import com.unicom.role_right_shiro.dto.UserUpdatePhoneDTO;
import com.unicom.role_right_shiro.entity.UserEntity;
import com.unicom.role_right_shiro.service.LoginService;
import com.unicom.role_right_shiro.service.LoginAuditContext;
import com.unicom.role_right_shiro.service.LoginAuditLogService;
import com.unicom.role_right_shiro.service.UserService;
import com.unicom.role_right_shiro.vo.CaptchaVO;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.utils.*;
import com.wf.captcha.SpecCaptcha;
import io.swagger.annotations.Api;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.shiro.SecurityUtils;
import org.apache.shiro.subject.Subject;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;


@RestController
@RequestMapping("/login")
@Slf4j
@Api(tags = "登录管理")
public class LoginController {

    @Resource
    private LoginService loginService;

    @Resource
    private LoginAuditLogService loginAuditLogService;

    @Resource
    private UserService userService;

    @Resource
    private RedisComponent redisUtil;

    @Resource
    private MessageUtils messageUtils;

    @PostMapping(value = "/loginCaptcha")
    @Operation(summary = "密码登录", description = "账号密码登录")
    public ResponseResult<String> login(@RequestBody LoginCaptchaDTO loginDto) {
        if (loginDto == null || StringUtils.isEmpty(loginDto.getUsername()) || StringUtils.isEmpty(loginDto.getPassword()) ||
                StringUtils.isEmpty(loginDto.getKey()) || StringUtils.isEmpty(loginDto.getCaptcha())) {
            return ResponseResult.error(IConstants.NULL_PARAM);
        }
        loginService.captchaCheck(loginDto.getKey(), loginDto.getCaptcha().toUpperCase());
        String token = loginService.loginCaptcha(RSAEncrypt.decrypt(loginDto.getUsername()),
                RSAEncrypt.decrypt(loginDto.getPassword()), auditContext());
        return ResponseResult.success(token);
    }

    @Operation(summary = "获取登录验证码")
    @GetMapping("/captcha")
    @ApiResponse(responseCode = "200", description = "success")
    public ResponseResult<CaptchaVO> captcha() {
        SpecCaptcha specCaptcha = new SpecCaptcha(130, 48, 5);
        String verCode = specCaptcha.text().toUpperCase();
        String key = UUID.randomUUID().toString();
        // 存入redis并设置过期时间为10分钟
        redisUtil.set(CacheNames.CAPTCHA_KEY + key, verCode, 10L, TimeUnit.MINUTES);
        // 将key和base64返回给前端
        CaptchaVO re = new CaptchaVO(key, specCaptcha.toBase64());
        return ResponseResult.success(re);
    }


    @GetMapping("/getLoginMessageCode")
    @Operation(summary = "获取登录短信验证码")
    public ResponseResult<String> getLoginMessageCode(@Parameter(name = "phoneNumber", description = "手机号码aes加密", required = true) @RequestParam("phoneNumber") String phoneNumber) {
        phoneNumber = AesEncryptUtil.aesEncrypt(RSAEncrypt.decrypt(phoneNumber));

        UserEntity userEntity = userService.getByUsername(phoneNumber);
        if (userEntity == null) {
            return ResponseResult.error(IConstants.USER_NOT_EXIST);
        }
        if (messageUtils.sendPhoneMessage(AesEncryptUtil.aesDecrypt(phoneNumber), CacheNames.TELEPHONE_PASSWORD_MEMORY, CacheNames.TELEPHONE_PASSWORD_KEY)) {
            return ResponseResult.success("发送成功");
        }
        return ResponseResult.error(IConstants.SEND_MESSAGE_ERROR);
    }
    public static final String FONT_PUBLIC_KEY ="MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEAwf8dB8r4iBZI7NCzf6J+nQOCqEOxxJwktGHtuLBEV/qTO99SiWCA7mgVvyIR2b4OQ1WoZcTLXrBO3ne6axEbL/TSLjZY3C3ARC/pJKoylVWXa2DU0VcELQHdRZJB/HPyn0iJL/dlcUHR5HdudpFSOIfIYnEUpwzXCxld6YMZyX6bsKZ82eJSZSUaN77z9kUQAW8f+poAxlIb50o/pr9pFVIdUewsJFAKcH1OGRes8d3m2Lfe5ome8ustuce0pfRzJZVXD2u7Hx32LprPhlYoc5nizfKxpYRrrpNAbIP+XV4yYmEkHalZFSSgajqK4H3BzzSHSZS68NYVbTgg6XBd1QIDAQAB";
    public static final String FOUNT_PRIVATE_KEY = "MIIEvQIBADANBgkqhkiG9w0BAQEFAASCBKcwggSjAgEAAoIBAQCkJU4PVSmFYOzLQw2vYPJgapUhtjJqDaol280s2W7y03xTVA7vaptTXH1az/POJ3Ap77HzWkS4irIWjHoxiHGb7+JG9y++FT4v0+7Re6upPboU36W/ZFMo9Sauu9phcQwLYU+yAaZCFRJvyqp36C9r5xAGlFAvPU20+HnMQ9N0WZZKeYzJFFO9u7y7lwCUeopF1qTbKRrt6JCgBL/i4DahJiyMDJvftNgM/D4oCsJBuJJGToVA6OfIkjUClhP+RZZeAwH+73zHxDaRrLhWJMIAr2nQhzarwB6OzCBkCfy/rlghFcZLLWXzCXr8k4UKOXDaQ/+mDhQDNNCKNlUGFSazAgMBAAECggEAcKkeE437Co2E2Nmz6dxbXuuoYdQAdCPe1U8wWoj+CnI3EaZO/eooo6WGcC7sgmE1LcNTWtho9FRVeP5/28FvYHzbzKNZxFgmL4OBlYwRPP6d2jfKNjuwjBr+qs1KTLjfcGwg2+cf6pk15z6tk9Drw1569FkVU+b6j6w/RICFAIRkeFB7umEPPLLkexBDI1zi+rSD4zo9TEIZSQ3VbJwdQls7akrq7nvBhr0mA7w41kFeVGsCLogCMG/WNH29FH98bAihczEdeabD315OJ7jzz2qdCXe0vjPJkokMdGDfP2ixBxRFwE3aOw/QUjLS1G8Tjs6w+bJ3UvVTYwdydTYQwQKBgQDraZZEgPgpa4Ih0wlKZEKdEmxtsHOUptjVTO5Swi+2foHU//tjEKy2P42HiIPHjckliY/ewuWPYhW5R5vlg85+4Yzb72NoVFN5mqvBLXIvZj5tDNq/OABapOCHhHPyRsQ8k4nBWrvLI+A3T+lu2TVduUSQDQQYYNX/sK4xWv8T4QKBgQCygDLf9JSD+7GiKMxfJGXDJP78+Y7wtSVWpoKHlvUGQO2f1b6uCSFYKycfv2cgqTwFQPULWDRpWicwocVXIUMqM65UkiumBi12zrsuemmaAWxBXGx6bGvfCV9eliBxoY5sk1DzSYmaE1ZAeF86nUDhaocid5sX/GFRafvBUaxNEwKBgQDJXQW2DwM2mskzGYrm4R/Br1Kj+LzEuHrc6PMqQwQA+/EeOt/S+x5gvbfX6MOf2/3kZ+hySQ+HOAUQ+Nm21qm5CkEsl3XWddr5N34WvULgnHplWQt7aPGUl1efU4LCCBovHpxEkdH0jvlpFqe7s3vccW7eMOQB3kLudThq60UowQKBgAdlDjZ+8GQjWjGIlSbf4CNcdf/O6uAH8RsM3N13IIF40R9NAJA/KpV3fDBxgnk06ZqiHUSyC8HNjVATc5RveVPXPkKcp5hCK0H/wHtlcNiDdJOkm43azgE4Zy4I9CEg+0B+Pd1GT6AFaw5SrkdEWnq8KgsAf3lX6EQyKs7Qbl3nAoGAFcicktSZFpumFAndhCyAl++LuD1G55YskDczG6NaAwEuErmo3NmDgskHT5/rQR+OzlVZGmeRD7mXjwrTqsWwuOS5hMppWiTr1qMVsIHAnOlYQgj+MdspO349j2MVpHgUiQkGpkHl/Sv4VP1sMJbkRmyRSBGDfEj7+wqJMyxTYVQ=";

    public static void main(String[] args) {
        System.out.println(AesEncryptUtil.aesDecrypt("iN+ew5/kvAuZXRQWJ0T3Uw=="));
        System.out.println(AesEncryptUtil.aesEncrypt("15673704744"));
        System.out.println(AesEncryptUtil.aesEncrypt("18673704947"));
        System.out.println(AesEncryptUtil.aesDecrypt("9vOwagAKY/p1Q0Jjt4cqwA=="));
        System.out.println(AesEncryptUtil.aesDecrypt("dfrHfDqkxXhh+59ALqyB8w=="));
        System.out.println(AesEncryptUtil.aesEncrypt("15608404073"));
        System.out.println(AesEncryptUtil.aesEncrypt("15576390553"));
        System.out.println(AesEncryptUtil.aesEncrypt("15607412070"));
        System.out.println(AesEncryptUtil.aesEncrypt("18166112113"));
        System.out.println(AesEncryptUtil.aesEncrypt("15608406960"));
        System.out.println(AesEncryptUtil.aesEncrypt("15607474920"));
        System.out.println(AesEncryptUtil.aesEncrypt("17347344555"));
        //
        System.out.println(AesEncryptUtil.aesDecrypt("aD1rInG19Q2Z0fzun1lXHQ=="));
        //ws3cf0N3Bjelss4cLr4gOw==
//        System.out.println();
//        String id = RSAEncrypt.encrypt("ws3cf0N3Bjelss4cLr4gOw==");
//        System.out.println("加密:" + id);
//        System.out.println("解密:" +RSAEncrypt.decrypt(id));
        System.out.println(RSAEncrypt.decrypt("gEmRpIUddw/Vd4v4qWjU9BUtC/CrIFXOTKJrPiNLjjGruFKrXuyNSaS92Rt1ZDzjz8b0xPZANuW0ZnP/QS50Tx/3Q9aZei97wpZ1i5HYz92IUsuvn7klTnzsTWKXEXWgqLRTagYJ9rQMhF+IcOYYUC1QVH4ejlUU8sGE0SI9PPwZ9rhlOAptOxrj78OiCS6U6X9fRjcsl1T16Sm2qvjjRVrH99IsGdsuM+zvMRC1A/1onZeKWY7bAdzBQ45g8d0cCpRjvTUyXzOjs5/btRZXGfrgtjstl7xyMUjCd720Vj8S1SQBafnLlecJiQpD6xaBkk3CF3H+zLKvqHEqmoIXuQ==",FOUNT_PRIVATE_KEY));
        System.out.println(AesEncryptUtil.aesDecrypt("ws3cf0N3Bjelss4cLr4gOw=="));
//        System.out.println(AesEncryptUtil.aesEncrypt(RSAEncrypt.decrypt("Ox5w+PS6RfWddXE4ReWZEA==")));
//        System.out.println(AesEncryptUtil.aesEncrypt(RSAEncrypt.decrypt("9vOwagAKY/p1Q0Jjt4cqwA==")));
//        System.out.println(AesEncryptUtil.aesEncrypt(RSAEncrypt.decrypt("Ox5w+PS6RfWddXE4ReWZEA==")));
    }

    @PostMapping("/loginPhone")
    @Operation(summary = "手机验证码登录")
    public ResponseResult<String> loginByPhone(@RequestBody LoginPhoneDTO loginDTO) {
        String phoneNumber = RSAEncrypt.decrypt(loginDTO.getUsername());
        Object relCode = redisUtil.get(CacheNames.TELEPHONE_PASSWORD_KEY + phoneNumber);
        if (relCode == null || !relCode.toString().equals(loginDTO.getCode())) {
            return ResponseResult.error(IConstants.ERROR_PHONE_CODE);
        }
        redisUtil.del(CacheNames.TELEPHONE_PASSWORD_KEY + phoneNumber);
        String token = loginService.loginByPhone(AesEncryptUtil.aesEncrypt(phoneNumber), auditContext());
        return ResponseResult.success(token);
    }

    @GetMapping("/getUpdateMessageCode")
    @Operation(summary = "获取修改密码短信验证码")
    public ResponseResult<String> getUpdateMessageCode(@Parameter(name = "phoneNumber", description = "手机号码aes加密", required = true) @RequestParam("phoneNumber") String phoneNumber) {
        phoneNumber = AesEncryptUtil.aesEncrypt(RSAEncrypt.decrypt(phoneNumber));

        UserEntity userEntity = userService.getByUsername(phoneNumber);
        if (userEntity == null) {
            return ResponseResult.error(IConstants.SEND_MESSAGE_ERROR);
        }
        if (messageUtils.sendUpdatePasswordMessage(AesEncryptUtil.aesDecrypt(phoneNumber), CacheNames.TELEPHONE_UPDATE_MEMORY, CacheNames.TELEPHONE_UPDATE_KEY)) {
            return ResponseResult.success("发送成功");
        }
        return ResponseResult.error(IConstants.SEND_MESSAGE_ERROR);
    }

    @PostMapping("/updatePassword")
    @Operation(summary = "修改密码")
    public ResponseResult<String> updatePassword(@RequestBody UserUpdatePasswordDTO userUpdatePasswordDTO) {
        String password = RSAEncrypt.decrypt(userUpdatePasswordDTO.getPassword());
        String phoneNumber = RSAEncrypt.decrypt(userUpdatePasswordDTO.getUsername());
        //校验密码强度
        if (!DataUtil.passwordCheck(password)) {
            return ResponseResult.error("弱密码");
        }
        Object relCode = redisUtil.get(CacheNames.TELEPHONE_UPDATE_KEY + phoneNumber);
        if (relCode == null || !relCode.toString().equals(userUpdatePasswordDTO.getCode()))
            return ResponseResult.error(IConstants.ERROR_PHONE_CODE);
        redisUtil.del(CacheNames.TELEPHONE_UPDATE_KEY + phoneNumber);
        userService.updatePassword(AesEncryptUtil.aesEncrypt(phoneNumber), password);
        return ResponseResult.success("修改成功");
    }

    @GetMapping("/getUpdatePhoneMessageCode")
    @Operation(summary = "获取修改手机号短信验证码", description = "验证码发送至新手机号")
    public ResponseResult<String> getUpdatePhoneMessageCode(@Parameter(name = "phoneNumber", description = "新手机号码RSA加密", required = true) @RequestParam("phoneNumber") String phoneNumber) {
        String newPhone = RSAEncrypt.decrypt(phoneNumber);
        if (!DataUtil.phoneCheck(newPhone)) {
            return ResponseResult.error("手机号格式不正确");
        }
        if (messageUtils.sendUpdatePhoneMessage(newPhone, CacheNames.TELEPHONE_UPDATE_PHONE_MEMORY, CacheNames.TELEPHONE_UPDATE_PHONE_KEY)) {
            return ResponseResult.success("发送成功");
        }
        return ResponseResult.error(IConstants.SEND_MESSAGE_ERROR);
    }

    @OperationLog("修改手机号")
    @PostMapping("/updatePhone")
    @Operation(summary = "修改手机号", description = "仅持有云网小微资源包的用户支持修改手机号")
    public ResponseResult<String> updatePhone(@RequestBody UserUpdatePhoneDTO dto) {
        if (dto == null || StringUtils.isEmpty(dto.getNewPhone()) || StringUtils.isEmpty(dto.getCode())) {
            return ResponseResult.error(IConstants.NULL_PARAM);
        }
        String newPhone = RSAEncrypt.decrypt(dto.getNewPhone());
        if (!DataUtil.phoneCheck(newPhone)) {
            return ResponseResult.error("手机号格式不正确");
        }
        Object relCode = redisUtil.get(CacheNames.TELEPHONE_UPDATE_PHONE_KEY + newPhone);
        if (relCode == null || !relCode.toString().equals(dto.getCode())) {
            return ResponseResult.error(IConstants.ERROR_PHONE_CODE);
        }
        redisUtil.del(CacheNames.TELEPHONE_UPDATE_PHONE_KEY + newPhone);
        userService.updatePhone(newPhone);
        return ResponseResult.success("修改成功");
    }

    @GetMapping("/getInfo")
    @Operation(summary = "获取当前用户信息")
    public ResponseResult<UserInfo> getUserInfo() {
        return ResponseResult.success(loginService.getInfo());
    }

    @GetMapping("/isYunwangxiaowei")
    @Operation(summary = "当前用户是否为云网小微用户", description = "仅持有云网小微资源包（名下有效资源包全部为云网小微类型）的用户返回 true")
    public ResponseResult<Boolean> isYunwangxiaowei() {
        return ResponseResult.success(userService.isYunwangxiaoweiUser());
    }

    @PostMapping("/logout")
    @Operation(summary = "登出")
    public ResponseResult<String> logout() {
        Subject subject = SecurityUtils.getSubject();
        Object sessionUser = subject.isAuthenticated()
                ? subject.getSession().getAttribute(IConstants.SESSION_USER_INFO) : null;
        subject.logout();
        Long userId = sessionUser instanceof UserInfo ? ((UserInfo) sessionUser).getId()
                : sessionUser instanceof UserEntity ? ((UserEntity) sessionUser).getId() : null;
        if (userId != null) {
            LoginAuditContext context = auditContext();
            loginAuditLogService.record(userId, "logout", context.getClientType(), context.getIp());
        }
        return ResponseResult.success("登出成功");
    }

    private LoginAuditContext auditContext() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            return new LoginAuditContext("unknown", "unknown");
        }
        HttpServletRequest request = attributes.getRequest();
        return new LoginAuditContext(request.getHeader("X-Client-Type"), request.getRemoteAddr());
    }


    @GetMapping("/getAppUrl")
    @Operation(summary = "获取app链接", tags = "登录管理")
    public ResponseResult<String> getAppUrl() {
        return ResponseResult.success(loginService.getAppUrl());
    }

    @GetMapping("/getNewVersion")
    @Operation(summary = "获取最新版本")
    public ResponseResult<Map<String, Object>> getNewVersion() {
        return ResponseResult.success(loginService.getNewVersion());
    }

    @PostMapping("/checkCode")
    @Operation(summary = "校验验证码")
    public ResponseResult<String> checkCode(@RequestBody UserUpdatePasswordDTO loginDTO) {
        String phoneNumber = RSAEncrypt.decrypt(loginDTO.getUsername());
        Object relCode = redisUtil.get(CacheNames.TELEPHONE_UPDATE_KEY + phoneNumber);
        if (relCode == null || !relCode.toString().equals(loginDTO.getCode())) {
            return ResponseResult.error(IConstants.ERROR_PHONE_CODE);
        }
        return ResponseResult.success("验证码正确");
    }
}
