package com.unicom.video_server.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class ResourceAlgorithmSceneVO {
    /**
     * 主键
     */
    @Schema(description = "资源包id")
    private Integer id;

    /**
     * cbssId唯一
     */
    @Schema(description = "cbssId唯一")
    private String cbssId;

    /**
     * 所属用户
     */
    @Schema(description = "所属用户")
    private String userName;

    /**
     * 绑定摄像头名称
     */
    @Schema(description = "绑定摄像头名称")
    private String cameraName;

    /**
     * 绑定摄像头id
     */
    @Schema(description = "绑定摄像头id")
    private Integer cameraId;

    /**
     * 生效日期
     */
    @JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd hh:mm:ss")
    @Schema(description = "生效日期")
    private LocalDateTime startDate;

    /**
     * 失效日期
     */
    @JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd hh:mm:ss")
    @Schema(description = "失效日期")
    private LocalDateTime endDate;

    /**
     * 算法资源包类型
     */
    @Schema(description = "算法资源包类型")
    private String type;

    @Schema(description = "算法列表")
    private List<String> algorithmNames;
}
