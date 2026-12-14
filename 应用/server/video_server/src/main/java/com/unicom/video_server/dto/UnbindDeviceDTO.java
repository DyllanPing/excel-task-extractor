package com.unicom.video_server.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;
import java.util.List;

@Data
public class UnbindDeviceDTO {
    @Schema(description = "资源包ID")
    @NotNull(message = "资源包ID不能为空")
    private Long resourceId;

    @Schema(description = "设备ID列表")
    @NotNull(message = "设备ID列表不能为空")
    private List<Long> equipmentIds;
}
