package com.unicom.video_server.dto;

import lombok.Getter;
import lombok.Setter;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Positive;

@Getter
@Setter
public class DeviceShareDTO {
    @NotNull(message = "设备ID不能为空")
    @Positive(message = "设备ID无效")
    private Long equipmentId;
}
