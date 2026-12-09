package com.unicom.role_right_shiro.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Date;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@TableName("open_api_operation_log")
public class OpenApiOperationLogEntity {

    @TableId(type = IdType.AUTO)
    private int id;

    private Long userId;

    private String ip;

    private String requestUri;

    private String methodType;

    private String requestFunction;

    private String param;

    private String description;

    private long timing;

    private boolean status;

    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;
}