package com.unicom.role_right_shiro.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class AdminUserQueryDTO {

    @Schema(description = "当前页码", defaultValue = "1")
    private Integer pageNum = 1;

    @Schema(description = "每页条数", defaultValue = "10")
    private Integer pageSize = 10;

    @Schema(description = "区域ID筛选")
    private String regionId;

    @Schema(description = "账号模糊搜索")
    private String username;

    @Schema(description = "姓名模糊搜索")
    private String realName;

    @Schema(description = "用户类型筛选：admin-管理员（含地市/区县管理员），normal-普通用户，yunwangxiaowei-云网小微用户，both-两种身份都有，不传返回全部")
    private String userType;
}
