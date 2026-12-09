package com.unicom.video_server.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class ResourceDataVO {
    /**
     * 总量
     */
    @Schema(description = "总量")
    private Integer total;

    /**
     * 使用中
     */
    @Schema(description = "使用中")
    private Integer usingCount;
    /**
     * 未使用
     */
    @Schema(description = "未使用")
    private Integer notUsingCount;

    /**
     * 已过期
     */
    @Schema(description = "已过期")
    private Integer outPeriodCount;

}
