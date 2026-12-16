package com.unicom.video_server.dto;

import com.unicom.video_server.enums.PlatformEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * @author yangmao
 * @date 2025/2/18 11:48
 * @description
 */

@Data
public class AddDeviceDTO {
    String deviceId;
    String channelId;
    String macAddress;
    /**
     * 平台id {@link PlatformEnum}
     * <p>1:ai商企视界,2:ai视界,3:明厨亮灶</p>
     */
    Integer platformId;
    /**
     * 设备状态（0离线,1在线,2未注册）
     */
    Integer online;
    /**
     * 是否删除[0:未删除,1:删除]
     */
    Integer isDeleted;
    /**
     * 接入方式[scan扫码接入有激活密码，hand手动接入没激活密码]
     */
    private String accessMethod;
    /**
     * 激活密码
     */
    private String activationPassword;
    /**
     * 摄像头本地sip端口
     */
    private String localPort;
}
