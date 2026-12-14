package com.unicom.video_server.dto;

import com.unicom.video_server.enums.PlatformEnum;
import io.swagger.annotations.ApiModel;
import lombok.Data;

/**
 * @author caiguangzhou
 * @date 2025/12/22 13:13
 * @description
 */

@Data
@ApiModel("设备删除 DTO")
public class DeleteDeviceDTO {
    String macAddress;
    /**
     * 平台id {@link PlatformEnum}
     * <p>1:ai商企视界,2:ai视界,3:明厨亮灶</p>
     */
    Integer platformId;
}
