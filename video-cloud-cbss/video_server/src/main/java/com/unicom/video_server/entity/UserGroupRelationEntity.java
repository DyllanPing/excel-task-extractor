package com.unicom.video_server.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("user_group_relation")
public class UserGroupRelationEntity {
    @TableId(type = IdType.AUTO)
    private Integer id;
    private Long userId;
    private Integer groupId;
    private Integer permissionLevel;
    private Date joinTime;
    private Date updateTime;
    @TableLogic
    private Integer deleteStatus;

}