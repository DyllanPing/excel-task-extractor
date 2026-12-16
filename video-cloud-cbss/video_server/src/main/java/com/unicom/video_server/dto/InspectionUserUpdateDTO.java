package com.unicom.video_server.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class InspectionUserUpdateDTO {

    @NotNull(message = "用户ID不能为空")
    @Schema(description = "被编辑的用户ID", required = true)
    private Long userId;

    @Schema(description = "新手机号（不传则不修改）")
    private String phone;

    @NotBlank(message = "真实姓名不能为空")
    @Schema(description = "真实姓名", required = true)
    private String realName;

    @NotBlank(message = "角色不能为空")
    @Schema(description = "角色: inspector / store_manager", required = true)
    private String inspectionRole;

    @Schema(description = "门店ID列表（store_manager时有效，全量覆盖）")
    private List<Long> storeIds;
}
