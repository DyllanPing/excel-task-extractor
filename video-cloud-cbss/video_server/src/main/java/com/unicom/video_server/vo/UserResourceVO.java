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
public class UserResourceVO {
    /**
     * 总用户量
     */
    @Schema(description = "总用户量")
    private Integer userCount;

    /**
     * 总资源包量
     */
    @Schema(description = "总资源包量")
    private Integer resourceCount;
}
