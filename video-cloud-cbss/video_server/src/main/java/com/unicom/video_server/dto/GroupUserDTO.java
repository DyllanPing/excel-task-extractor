package com.unicom.video_server.dto;


import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.util.Date;

@Data
public class GroupUserDTO {
    String userGroupId;
    String userId;
    String userName;
    String groupName;
    Integer groupId;
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    Date loginTime;
    String permissionLevel;
}
