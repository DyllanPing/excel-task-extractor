package com.unicom.video_server.component;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.unicom.common.IConstants;
import lombok.extern.slf4j.Slf4j;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 明厨亮灶平台开放接口调用组件。
 * <p>
 * 与 {@link VideoPlatformComponent}（视频中台）区分：本组件对接的是明厨亮灶平台自身的 {@code /openApi}
 * 开放接口。当前仅用于「设备激活状态通知」——设备在本平台激活后，主动通知明厨亮灶平台更新其设备激活状态，
 * 避免对方定时轮询查询。
 * </p>
 * <p>
 * 该接口按约定暂不验签（与平台既有的 {@code /prod-api/openApi/api/play} 转发一致），故仅做 JSON POST。
 * </p>
 *
 * @author caiguangzhou
 */
@Slf4j
@Component
public class MclzOpenApiComponent {

    private static final MediaType JSON_MEDIA_TYPE = MediaType.parse("application/json; charset=utf-8");

    /**
     * 通知接口地址形如 {@code https://mclz.5gweilaixilie.cn/prod-api/openApi/device/activationNotify}。
     * <p>作为旁路调用，超时时间取 10 秒，避免异常情况下长期占用线程。</p>
     */
    private static final OkHttpClient CLIENT = new OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .build();

    @Value("${mclz.api.activation-notify-url}")
    private String activationNotifyUrl;

    /**
     * 通知明厨亮灶平台：设备已激活。
     * <p>
     * 只接收标量字段而非 {@code EquipmentCameraEntity}：一来避免组件与数据库实体耦合，
     * 二来便于调用方快照后交给异步线程执行，不会被其他线程后续修改。
     * </p>
     * <p>
     * <b>尽力而为</b>：明厨亮灶平台是旁路系统，通知失败不得影响设备获取激活密码的主流程，
     * 因此本方法吞掉所有异常，失败只记 WARN 日志（对齐项目「外部调用失败但不影响主流程」的既有约定）。
     * </p>
     *
     * @param deviceId   设备编码
     * @param channelId  通道编码
     * @param macAddress MAC地址/SN码
     */
    public void notifyDeviceActivation(String deviceId, String channelId, String macAddress) {
        Map<String, Object> data = new HashMap<>();
        data.put("deviceId", deviceId);
        data.put("channelId", channelId);
        data.put("macAddress", macAddress);
        // 激活为一次性变更，只在 0→1 时通知，固定传 1
        data.put("isActivation", 1);
        Map<String, Object> body = new HashMap<>();
        body.put("data", data);
        String jsonBody = JSON.toJSONString(body);

        try {
            Request request = new Request.Builder()
                    .url(activationNotifyUrl)
                    .post(RequestBody.create(JSON_MEDIA_TYPE, jsonBody))
                    .build();
            log.info("[明厨亮灶] 通知设备激活状态, url={}, 入参: {}", activationNotifyUrl, jsonBody);
            try (Response response = CLIENT.newCall(request).execute()) {
                String responseBody = response.body() == null ? null : response.body().string();
                if (!response.isSuccessful()) {
                    // HTTP 层失败（网关不可达、502/404 等）
                    log.warn("[明厨亮灶] 通知设备激活状态失败, statusCode={}, 响应: {}, 入参: {}",
                            response.code(), responseBody, jsonBody);
                } else if (isBusinessFailure(responseBody)) {
                    // 明厨亮灶侧返回 HTTP 200 但业务码非 200（对方用 ResponseResult 包装，不改变 HTTP 状态码），
                    // 例如设备在对方不存在、isActivation 非 1 等，须与真正成功区分开，否则日志会误报成功
                    log.warn("[明厨亮灶] 通知设备激活状态被拒绝, 响应: {}, 入参: {}", responseBody, jsonBody);
                } else {
                    log.info("[明厨亮灶] 通知设备激活状态响应: {}", responseBody);
                }
            }
        } catch (Exception e) {
            // 旁路通知，失败不影响设备激活主流程
            log.warn("[明厨亮灶] 通知设备激活状态异常, url={}, macAddress={}, 入参: {}",
                    activationNotifyUrl, macAddress, jsonBody, e);
        }
    }

    /**
     * 判断响应是否为业务失败。
     * <p>明厨亮灶侧统一返回 {@code ResponseResult}（{@code {"code":200,...}}），失败时 HTTP 状态码仍为 200，
     * 因此必须读 body 里的 {@code code}；响应体不是合法 JSON 时按失败处理，避免漏报。</p>
     *
     * @param responseBody 响应体，可能为 null
     * @return true-业务失败
     */
    private boolean isBusinessFailure(String responseBody) {
        Integer code;
        try {
            JSONObject jsonObject = JSON.parseObject(responseBody);
            code = jsonObject == null ? null : jsonObject.getInteger("code");
        } catch (Exception e) {
            return true;
        }
        return code == null || IConstants.RESULT_INT_SUCCESS != code;
    }
}
