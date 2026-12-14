package com.unicom.video_server.vo;


import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.List;

@Data
public class AddResourceVO {
    //用户名
    private String username;
    //资源包信息
    private List<ResourceInfo> resources;

    @Data
    @NoArgsConstructor
    public static class ResourceInfo{
        private Integer recordDays;
        private Integer typeValue;
        private Integer num;
        @JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd")
        private Date startDate;
        @JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd")
        private Date endDate;

        @Schema(description = "资源包类型：1-云存储，2-AI算法，3-平台推送")
        private Integer resourceType;
    }
}
