package com.unicom.role_right_shiro.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.util.Map;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class UserInfo implements Serializable {

    private static final long serialVersionUID = 11239542432L;

    @Schema(description = "用户信息")
    private Long id;

    @Schema(description = "用户名")
    private String username;

    @Schema(description = "区域id")
    private String regionId;

    @Schema(description = "头像")
    private String profilePic;

    @Schema(description = "是否地市账号：0-否，1-是，2-是区县管理员")
    private Integer isCityAccount;

    private Map<String,Object> dict;

    @Schema(description = "在某个用户组的权限")
    private String permissionLevel;
    private Long userGroupId;
    private Integer groupId;
}
