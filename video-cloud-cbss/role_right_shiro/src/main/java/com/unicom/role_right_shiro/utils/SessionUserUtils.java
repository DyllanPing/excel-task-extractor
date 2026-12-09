package com.unicom.role_right_shiro.utils;

import com.alibaba.fastjson2.JSON;
import com.unicom.common.IConstants;
import com.unicom.role_right_shiro.vo.UserInfo;
import com.unicom.utils.AesEncryptUtil;
import com.unicom.utils.RSAEncrypt;
import org.apache.shiro.SecurityUtils;
import org.apache.shiro.authz.UnauthenticatedException;


public class SessionUserUtils {
    private SessionUserUtils() {

    }

    public static UserInfo getUser() {
        Object object = SecurityUtils.getSubject().getSession().getAttribute(IConstants.SESSION_USER_INFO);
        if (object == null)
            throw new UnauthenticatedException();

        UserInfo user = JSON.parseObject(JSON.toJSON(object).toString(), UserInfo.class);
        if (user == null)
            throw new UnauthenticatedException();
        return user;
    }
    public static final String FOUNT_PRIVATE_KEY = "MIIEvQIBADANBgkqhkiG9w0BAQEFAASCBKcwggSjAgEAAoIBAQCkJU4PVSmFYOzLQw2vYPJgapUhtjJqDaol280s2W7y03xTVA7vaptTXH1az/POJ3Ap77HzWkS4irIWjHoxiHGb7+JG9y++FT4v0+7Re6upPboU36W/ZFMo9Sauu9phcQwLYU+yAaZCFRJvyqp36C9r5xAGlFAvPU20+HnMQ9N0WZZKeYzJFFO9u7y7lwCUeopF1qTbKRrt6JCgBL/i4DahJiyMDJvftNgM/D4oCsJBuJJGToVA6OfIkjUClhP+RZZeAwH+73zHxDaRrLhWJMIAr2nQhzarwB6OzCBkCfy/rlghFcZLLWXzCXr8k4UKOXDaQ/+mDhQDNNCKNlUGFSazAgMBAAECggEAcKkeE437Co2E2Nmz6dxbXuuoYdQAdCPe1U8wWoj+CnI3EaZO/eooo6WGcC7sgmE1LcNTWtho9FRVeP5/28FvYHzbzKNZxFgmL4OBlYwRPP6d2jfKNjuwjBr+qs1KTLjfcGwg2+cf6pk15z6tk9Drw1569FkVU+b6j6w/RICFAIRkeFB7umEPPLLkexBDI1zi+rSD4zo9TEIZSQ3VbJwdQls7akrq7nvBhr0mA7w41kFeVGsCLogCMG/WNH29FH98bAihczEdeabD315OJ7jzz2qdCXe0vjPJkokMdGDfP2ixBxRFwE3aOw/QUjLS1G8Tjs6w+bJ3UvVTYwdydTYQwQKBgQDraZZEgPgpa4Ih0wlKZEKdEmxtsHOUptjVTO5Swi+2foHU//tjEKy2P42HiIPHjckliY/ewuWPYhW5R5vlg85+4Yzb72NoVFN5mqvBLXIvZj5tDNq/OABapOCHhHPyRsQ8k4nBWrvLI+A3T+lu2TVduUSQDQQYYNX/sK4xWv8T4QKBgQCygDLf9JSD+7GiKMxfJGXDJP78+Y7wtSVWpoKHlvUGQO2f1b6uCSFYKycfv2cgqTwFQPULWDRpWicwocVXIUMqM65UkiumBi12zrsuemmaAWxBXGx6bGvfCV9eliBxoY5sk1DzSYmaE1ZAeF86nUDhaocid5sX/GFRafvBUaxNEwKBgQDJXQW2DwM2mskzGYrm4R/Br1Kj+LzEuHrc6PMqQwQA+/EeOt/S+x5gvbfX6MOf2/3kZ+hySQ+HOAUQ+Nm21qm5CkEsl3XWddr5N34WvULgnHplWQt7aPGUl1efU4LCCBovHpxEkdH0jvlpFqe7s3vccW7eMOQB3kLudThq60UowQKBgAdlDjZ+8GQjWjGIlSbf4CNcdf/O6uAH8RsM3N13IIF40R9NAJA/KpV3fDBxgnk06ZqiHUSyC8HNjVATc5RveVPXPkKcp5hCK0H/wHtlcNiDdJOkm43azgE4Zy4I9CEg+0B+Pd1GT6AFaw5SrkdEWnq8KgsAf3lX6EQyKs7Qbl3nAoGAFcicktSZFpumFAndhCyAl++LuD1G55YskDczG6NaAwEuErmo3NmDgskHT5/rQR+OzlVZGmeRD7mXjwrTqsWwuOS5hMppWiTr1qMVsIHAnOlYQgj+MdspO349j2MVpHgUiQkGpkHl/Sv4VP1sMJbkRmyRSBGDfEj7+wqJMyxTYVQ=";

    public static boolean isAdmin() {
//        String name = getUser().getUsername();
//        return "admin".equals(RSAEncrypt.decrypt(name,FOUNT_PRIVATE_KEY));
        return getUser().getUsername().equals(AesEncryptUtil.aesEncrypt("admin"));
    }
}
