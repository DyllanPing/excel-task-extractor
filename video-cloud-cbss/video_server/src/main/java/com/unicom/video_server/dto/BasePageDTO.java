package com.unicom.video_server.dto;

import lombok.Data;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;

@Data
public class BasePageDTO {
    @NotNull @Min(1)
    private Integer pageNum = 1;
    @NotNull @Min(1)
    private Integer pageSize = 10;
}
