package com.unicom.utils;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.unicom.handler.ServiceException;
import lombok.extern.slf4j.Slf4j;
import org.apache.http.HttpStatus;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.protocol.HTTP;
import org.apache.http.util.EntityUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Date;
import java.util.Map;

@Slf4j
@Component
public class MessageUtils {

    @Resource
    private RedisComponent redisUtil;

    @Resource
    private ApplicationEventPublisher eventPublisher;

    @Value("${unicom.message.url}")
    public static final String SEND_PH_MSG_URL = "https://xycenter.5gweilaixilie.cn/weixin/sign/sendAsyncMsg";

    /** 短信模板ID：登录验证码 */
    public static final String TEMPLATE_ID_LOGIN = "AISJ-loginVerificationCode";
    /** 短信模板ID：修改密码验证码 */
    public static final String TEMPLATE_ID_UPDATE_PASSWORD = "SQSJ-xiugaimima";
    /** 短信模板ID：修改手机号验证码 */
    public static final String TEMPLATE_ID_UPDATE_PHONE = "SQSJ-xiugaishoujihao";
    public static final String TEMPLATE_ID_OPEN_ACCOUNT = "AISJ-platformOpeningNotice";
    public static final String TEMPLATE_ID_ALARM = "SQSJ-yichangqingkuang";

    public static String sendPostKeyVal(String jsonParam, String url, int timeOut) {
        CloseableHttpClient httpclient = HttpClients.createDefault();
        RequestConfig requestConfig = RequestConfig.custom().setConnectionRequestTimeout(timeOut)
                .setSocketTimeout(timeOut).setConnectTimeout(timeOut).build();

        HttpPost post = new HttpPost(url);
        String content = "";
        try {
            StringEntity entity = new StringEntity(jsonParam);
            entity.setContentEncoding(HTTP.UTF_8);
            post.setConfig(requestConfig);
            post.setEntity(entity);
            post.setHeader("content-type", "application/json;charset=utf-8");
            post.setHeader("Accept-Encoding", "identity");

            CloseableHttpResponse response = httpclient.execute(post);
            // 判断网络连接状态码是否正常(0--200都数正常)
            if (response.getStatusLine().getStatusCode() == HttpStatus.SC_OK) {
                content = EntityUtils.toString(response.getEntity(), "UTF-8");
            }
            EntityUtils.consume(response.getEntity());//完全消耗
        } catch (IOException e) {
            log.info(e.getMessage());
        }
        try {
            httpclient.close();
        } catch (IOException e) {
            log.info(e.getMessage());
        }
        return content;
    }

    public static Map<String, Object> getSendBody(String tel, String number) {
        Map<String, Object> params = new HashMap<>();
        params.put("appid", "fc64b06c053e4bc4a29a81dcd1d74caf");
        Map<String, Object> content = new HashMap<>();
        content.put("arg1", number);
        content.put("arg2", 3);
        Map<String, Object> contentBody = new HashMap<>();
        contentBody.put("pipelinetype", "2");
        contentBody.put("templateid", "SPYPT-yanzhengma");
        contentBody.put("msgbatchid", "01");
        JSONArray array = new JSONArray();
        array.add(tel);
        contentBody.put("userArray", array.toJSONString());
        params.put("content", AesEncryptUtil.aesEncrypt(JSON.toJSONString(contentBody), "8qZqCyq5dLmxJnDhJZ3BvNGUBF4BHBKw"));
        params.put("contentbody", AesEncryptUtil.aesEncrypt(JSON.toJSONString(content), "8qZqCyq5dLmxJnDhJZ3BvNGUBF4BHBKw"));
        return params;
    }

    /**
     * 构建验证码短信报文体（arg2=验证码），各场景仅模板ID与 arg1 取值不同
     *
     * @param tel               接收短信的手机号
     * @param number            短信验证码
     * @param templateId        短信模板ID
     * @param arg1WithUserSuffix arg1 是否追加"用户"后缀：登录模板要求追加；修改密码/修改手机号模板内容已含"用户"，arg1 仅为脱敏手机号
     */
    public static Map<String, Object> getSendBodyByTemplate(String tel, String number, String templateId, boolean arg1WithUserSuffix) {
        Map<String, Object> content = new HashMap<>();
        String encrypted = maskPhoneMiddleFour(tel);
        content.put("arg1", arg1WithUserSuffix ? encrypted + "用户" : encrypted);
        content.put("arg2", number);
        return getSendBodyByTemplate(tel, content, templateId);
    }

    /** 复用短信平台报文和加密方式，变量由对应发送入口提供。 */
    public static Map<String, Object> getSendBodyByTemplate(String tel, Map<String, Object> content, String templateId) {
        Map<String, Object> params = new HashMap<>();
        params.put("appid", "88e24f64d4654abb830bfa3f948358c1");
        Map<String, Object> contentBody = new HashMap<>();
        contentBody.put("pipelinetype", "2");
        contentBody.put("templateid", templateId);
        contentBody.put("msgbatchid", "01");
        JSONArray array = new JSONArray();
        array.add(tel);
        contentBody.put("userArray", array.toJSONString());
        params.put("content", AesEncryptUtil.aesEncrypt(JSON.toJSONString(contentBody), "DUbkA4b0kJkl4tKZhtRcPEWZ08UjYkoU"));
        params.put("contentbody", AesEncryptUtil.aesEncrypt(JSON.toJSONString(content), "DUbkA4b0kJkl4tKZhtRcPEWZ08UjYkoU"));
        return params;
    }

    public static Map<String, Object> getSendBodyNew(String tel, String number) {
        return getSendBodyByTemplate(tel, number, TEMPLATE_ID_LOGIN, true);
    }

    public boolean sendPhoneMessage(String telephone, String memoryType, String keyType) {
        return sendPhoneMessage(telephone, memoryType, keyType, TEMPLATE_ID_LOGIN, true);
    }

    /**
     * 发送修改密码验证码短信
     */
    public boolean sendUpdatePasswordMessage(String telephone, String memoryType, String keyType) {
        return sendPhoneMessage(telephone, memoryType, keyType, TEMPLATE_ID_UPDATE_PASSWORD, false);
    }

    /**
     * 发送修改手机号验证码短信
     */
    public boolean sendUpdatePhoneMessage(String telephone, String memoryType, String keyType) {
        return sendPhoneMessage(telephone, memoryType, keyType, TEMPLATE_ID_UPDATE_PHONE, false);
    }

    /**
     * 发送验证码短信（公共发送逻辑：发送频率限制 + 生成验证码 + 存入 Redis）
     *
     * @param telephone          接收短信的手机号
     * @param memoryType         发送频率限制的 Redis key 前缀
     * @param keyType            验证码存储的 Redis key 前缀
     * @param templateId         短信模板ID
     * @param arg1WithUserSuffix arg1 是否追加"用户"后缀，见 {@link #getSendBodyByTemplate}
     */
    public boolean sendPhoneMessage(String telephone, String memoryType, String keyType, String templateId, boolean arg1WithUserSuffix) {
        String redisLock=memoryType + "lock:" + telephone;
        if (redisUtil.hasKey(redisLock)) {
            throw new ServiceException("短信发送频率太快");
        } else {
            redisUtil.set(redisLock, "lock", 60L);
        }
        Object memory = redisUtil.get(memoryType + telephone);
        if (memory != null) {
            throw new ServiceException("短信发送频率太快");
        }
        //生成6位验证码
        String value = RandomUtils.generateNum(6);
        Map<String, Object> params = MessageUtils.getSendBodyByTemplate(telephone, value, templateId, arg1WithUserSuffix);

        String jsonParam = JSON.toJSONString(params);
        String result = sendAndRecord(telephone, templateId, jsonParam);
        if (result.contains("发送成功")) {
            // 存入redis并设置过期时间为3分钟
            redisUtil.set(keyType + telephone, value, 180L);
            // 一分钟内不能再次获取验证码
            redisUtil.set(memoryType + telephone, "memory:" + telephone, 60L);
            log.info("短信发送成功");
            redisUtil.del(redisLock);
            return true;
        } else {
            redisUtil.del(redisLock);
            return false;
        }
    }

    public boolean sendOpenAccountMessage(String telephone,String orderTime){
        Map<String, Object> params = new HashMap<>();
        params.put("appid", "88e24f64d4654abb830bfa3f948358c1");
        Map<String, Object> content = new HashMap<>();
        content.put("arg1", telephone+"用户");
        content.put("arg2", orderTime);
        Map<String, Object> contentBody = new HashMap<>();
        contentBody.put("pipelinetype", "2");
        contentBody.put("templateid", TEMPLATE_ID_OPEN_ACCOUNT);
        contentBody.put("msgbatchid", "01");
        JSONArray array = new JSONArray();
        array.add(telephone);
        contentBody.put("userArray", array.toJSONString());
        params.put("content", AesEncryptUtil.aesEncrypt(JSON.toJSONString(contentBody), "DUbkA4b0kJkl4tKZhtRcPEWZ08UjYkoU"));
        params.put("contentbody", AesEncryptUtil.aesEncrypt(JSON.toJSONString(content), "DUbkA4b0kJkl4tKZhtRcPEWZ08UjYkoU"));
        String result = sendAndRecord(telephone, TEMPLATE_ID_OPEN_ACCOUNT, JSON.toJSONString(params));
        if (result.contains("发送成功")) {
            log.info("开户短信网关受理成功");
            return true;
        } else {
            log.warn("开户短信未获得网关受理成功结果");
            return false;
        }
    }

    /** 告警模板：arg1设备名、arg2告警时间、arg3算法名；沿用统一发送记录。 */
    public boolean sendAlarmMessage(String telephone, String equipmentName, String alarmTime, String algorithmName) {
        Map<String, Object> content = new HashMap<>();
        content.put("arg1", equipmentName);
        content.put("arg2", alarmTime);
        content.put("arg3", algorithmName);
        String result = sendAndRecord(telephone, TEMPLATE_ID_ALARM,
                JSON.toJSONString(getSendBodyByTemplate(telephone, content, TEMPLATE_ID_ALARM)));
        return result.contains("发送成功");
    }

    private String sendAndRecord(String telephone, String templateId, String jsonParam) {
        Date sendTime = new Date();
        String status = "UNKNOWN";
        String resultCode = "SEND_EXCEPTION";
        try {
            String result = sendPostKeyVal(jsonParam, SEND_PH_MSG_URL, 30000);
            if (result != null && result.contains("发送成功")) {
                status = "ACCEPTED";
                resultCode = "GATEWAY_ACCEPTED";
            } else if (result == null || result.trim().isEmpty()) {
                resultCode = "EMPTY_RESPONSE";
            } else {
                status = "FAILED";
                resultCode = "GATEWAY_REJECTED";
            }
            return result == null ? "" : result;
        } finally {
            // 公共模块只发布脱敏元数据，由业务层独立落库；不保存验证码、密钥或网关原始报文。
            String receiver = telephone != null && telephone.matches("1[0-9]{10}")
                    ? maskPhoneMiddleFour(telephone) : "invalid";
            try {
                eventPublisher.publishEvent(new SmsSendEvent(receiver, templateId, sendTime, status, resultCode));
            } catch (Exception e) {
                log.warn("短信发送记录写入失败, receiver={}, templateId={}", receiver, templateId, e);
            }
        }
    }

    // 脱敏工具方法
    public static String maskPhoneMiddleFour(String phone) {
        if (phone == null || phone.length() < 7) {
            return phone; // 长度不足时返回原值
        }
        return phone.replaceAll("(\\d{3})\\d{4}(\\d{4})", "$1****$2");
    }
}
