package com.unicom.video_server.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class RegionUserResourceVO {
    /**
     * 区域id
     */
    @Schema(description = "区域id")
    private String regionCode;
    /**
     * 区域名称
     */
    @Schema(description = "区域名称")
    private String region;

    /**
     * 用户量
     */
    @Schema(description = "用户量")
    private Integer userCount;
    /**
     * 资源包量
     */
    @Schema(description = "资源包量")
    private Integer resourceCount;

    /**
     * 用户量占比
     */
    @Schema(description = "用户量占比")
    private BigDecimal userRate;
    /**
     * 资源量占比
     */
    @Schema(description = "资源量占比")
    private BigDecimal resourceRate;
}
