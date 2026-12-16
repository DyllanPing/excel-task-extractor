package com.unicom.video_server.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;
import java.util.Date;
import java.util.List;

@Data
public class AddGroupInfoDTO {
    private Integer id;
    @NotNull(message = "分组名称不能为空")
    private String groupName;
    private Long creator;
    private Date createTime;
    private String remark;
    private List<String> cameraList;
}
