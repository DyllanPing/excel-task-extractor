package com.unicom.video_server.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("user_camera_polling")
public class UserCameraPollingEntity {
    @TableId(type = IdType.AUTO)
    private Integer id;
    private Long userId;
    private String cameraId;
    @TableLogic
    private Integer deleteStatus;

}