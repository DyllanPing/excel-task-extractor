package com.unicom.video_server.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * @TableName enterprise_phone_log
 */
@TableName(value = "enterprise_phone_log")
@Data
public class EnterprisePhoneLogEntity implements Serializable {

    @TableId(type = IdType.AUTO)
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long id;

    @TableField(value = "enterprise_id")
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long enterpriseId;

    @TableField(value = "order_id")
    private String orderId;

    @TableField(value = "old_admin_user")
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long oldAdminUser;

    @TableField(value = "new_admin_user")
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Long newAdminUser;

    @TableField(value = "is_revoked")
    private Integer isRevoked;

    @TableField(value = "create_time")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;
}
