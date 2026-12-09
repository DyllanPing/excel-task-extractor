package com.unicom.video_server.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.util.List;

@Data
public class BindDeviceDTO {
    @Schema(description = "资源包ID")
    @NotNull(message = "资源包ID不能为空")
    private Long resourceId;

    @Schema(description = "设备ID列表")
    @NotEmpty(message = "设备ID列表不能为空")
    private List<Long> equipmentIds;

    /**
     * 操作人用户ID。若在长耗时请求中调用绑定（如先调中台再落库），建议由调用方在请求开始时传入，
     * 避免事务内再读 Session 时 Session 已过期导致 UnknownSessionException。
     */
    @Schema(description = "操作人用户ID（可选，用于避免事务内依赖 Session）")
    private Long operatorUserId;
}
