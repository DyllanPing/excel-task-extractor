package com.unicom.video_server.dto;

import lombok.Data;
import javax.validation.constraints.NotNull;
import java.util.List;

@Data
public class InspectionCameraItemsDTO {
    @NotNull(message = "门店ID不能为空")
    private Long storeId;
    @NotNull(message = "摄像头ID不能为空")
    private Long equipmentId;
    @NotNull(message = "点检项集合不能为空，清空请传空数组")
    private List<Long> itemIds;
}
