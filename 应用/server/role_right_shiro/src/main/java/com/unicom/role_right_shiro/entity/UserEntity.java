package com.unicom.role_right_shiro.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@TableName("sys_user")
public class UserEntity implements Serializable {

    private static final long serialVersionUID = 7809658651537184104L;

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private String username;
    private String realName;
    private String password;
    private String salt;
    private String regionId;
    private String profilePic;
    private Date createTime;
    private Date updateTime;
    private boolean deleteStatus;
    private Date loginTime;
    private Date lastTime;
    private Long creator;
    private Long pollingTime;
    private Integer isCityAccount;
    private Integer maxGroupMember;
}
