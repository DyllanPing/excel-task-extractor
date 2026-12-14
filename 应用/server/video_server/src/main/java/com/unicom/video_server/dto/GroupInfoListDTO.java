package com.unicom.video_server.dto;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.unicom.role_right_shiro.vo.UserInfo;
import lombok.Data;

import java.util.Date;
import java.util.List;


@Data
public class GroupInfoListDTO {
    @TableId(type = IdType.AUTO)
    private Integer id;
    private String groupName;
    private Integer createdByOther;
    private Integer userCount;
    private Integer deviceCount;
    private Integer isDefault;
    private Integer permissionLevel;
    private List<UserInfo> userInfoList;
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;
}
