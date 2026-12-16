package com.unicom.video_server.dto;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * 推送方式配置分页查询 DTO
 */
@Setter
@Getter
@Accessors(chain = true)
public class PushConfigQueryDTO {

    private String regionId;

    private String equipmentName;

    private Integer algorithmId;

    private Integer pushMethod;

    private Integer pageNum = 1;

    private Integer pageSize = 10;
}
