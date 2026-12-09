package com.unicom.video_server.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;

/**
 * SIP 服务参数
 */
@Getter
@Setter
@Accessors(chain = true)
@AllArgsConstructor
@NoArgsConstructor
@ToString
public class SipConfigVO {

    @Schema(description = "SIP服务ID")
    private String sipId;

    @Schema(description = "SIP服务IP")
    private String sipIp;

    @Schema(description = "SIP服务端口")
    private String sipPort;

    @Schema(description = "SIP域")
    private String sipDomain;

    @Schema(description = "SIP密码（加密）")
    private String accountPwd;

    @Schema(description = "注册间隔(秒)")
    private String registerInterval;

    @Schema(description = "设备本地SIP端口")
    private String localPort;
}

