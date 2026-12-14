package com.unicom.video_server.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "删除AI资源包下某设备全部AI配置的请求参数")
public class RemoveAiDeviceConfigDTO {

    @Schema(description = "资源包ID（字符串形式的Long）")
    private String resourceId;

    @Schema(description = "设备主键ID")
    private Long equipmentId;
}

