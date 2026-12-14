package com.unicom.video_server.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class AlgorithmSceneConfigurationVO {
    @Schema(description = "是否配置")
    private Boolean configured;

    @Schema(description = "算法id")
    private Integer algorithmId;

    @Schema(description = "算法名称")
    private String algorithmName;

    @Schema(description = "算法编码")
    private String algorithmCode;

    @Schema(description = "设备id")
    private String equipmentId;

    @Schema(description = "设备名称")
    private String equipmentName;

    @Schema(description = "算法场景资源包名称")
    private String resourceAlgorithmSceneName;

    @Schema(description = "是否开启")
    private Boolean isStarted;

    @Schema(description = "是否需要间隔时间")
    private Boolean isNeedIntervalTime;

    @Schema(description = "该算法对应的资源包ID（可选、有剩余时优先返回设备已绑定的资源包）；序列化为字符串避免前端 JS 大数精度丢失")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long resourceId;

    @Schema(description = "对应资源包的剩余可用量（与 /set 校验口径一致）；null 表示该资源包不限制额度")
    private Integer remainCount;
}
