package com.unicom.video_server.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import javax.validation.constraints.NotNull;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class CheckStoreSwitchDTO {

    @NotNull(message = "门店ID不能为空")
    @Schema(description = "目标门店ID", required = true)
    private Long storeId;

    @Schema(description = "用户ID（不传则默认当前用户）")
    private Long userId;
}
