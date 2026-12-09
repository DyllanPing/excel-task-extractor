package com.unicom.role_right_shiro.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Date;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class AdminUserVO {

    @Schema(description = "主键")
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long id;

    @Schema(description = "账号（脱敏后的手机号）")
    private String username;

    @Schema(description = "姓名")
    private String realName;

    @Schema(description = "所属区域ID")
    private String regionId;

    @Schema(description = "所属区域名称")
    private String regionName;

    @Schema(description = "创建时间")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @Schema(description = "用户类型：admin-管理员（含地市/区县管理员），normal-普通用户，yunwangxiaowei-云网小微用户，both-两种身份都有")
    private String userType;
}
