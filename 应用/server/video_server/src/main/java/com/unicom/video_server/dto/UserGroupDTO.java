package com.unicom.video_server.dto;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;

import java.util.Date;
import java.util.List;

@Data
public class UserGroupDTO {
    private List<String> userNames;
    private Integer groupId;
    private String permissionLevel;
    private Date joinTime;
    private Date updateTime;
    private Integer deleteStatus;
}
