package com.unicom.video_server.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("oss_servers")
public class OssServersEntity {

    @TableId(type = IdType.AUTO)
    private Integer id;

    private String name;

    private String regionId;
}
