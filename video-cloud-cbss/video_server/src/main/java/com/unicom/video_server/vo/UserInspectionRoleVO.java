package com.unicom.video_server.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Data
public class UserInspectionRoleVO {

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    @Schema(description = "角色记录ID")
    private Long id;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    @Schema(description = "用户ID")
    private Long userId;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    @Schema(description = "所属企业ID")
    private Long enterpriseId;

    @Schema(description = "企业名称")
    private String enterpriseName;

    @Schema(description = "角色标识")
    private String inspectionRole;

    @Schema(description = "角色名称(中文)")
    private String roleName;

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    @Schema(description = "绑定门店ID")
    private Long storeId;

    @Schema(description = "门店名称")
    private String storeName;

    @Schema(description = "关联门店列表（门店员工时有值）")
    private List<StoreInfo> stores;

    @Schema(description = "手机号")
    private String phone;

    @Schema(description = "真实姓名")
    private String realName;

    @Data
    public static class StoreInfo {
        @JsonFormat(shape = JsonFormat.Shape.STRING)
        @Schema(description = "门店ID")
        private Long storeId;

        @Schema(description = "门店名称")
        private String storeName;
    }
}
