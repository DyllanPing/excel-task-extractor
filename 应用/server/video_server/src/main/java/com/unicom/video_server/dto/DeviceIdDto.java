package com.unicom.video_server.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 功能描述:
 *
 * @author Lil_Seven
 * @version [视频云V1.1]
 */


@NoArgsConstructor
@Data
public class DeviceIdDto {

    @JsonProperty("deviceIdList")
    private List<DeviceIdListDTO> deviceIdList;

    /**
     * 实现深拷贝方法
     * @return DeviceIdDto
     */
    public DeviceIdDto deepCopy() {
        DeviceIdDto copy = new DeviceIdDto();
        if (deviceIdList != null) {
            // 使用流API进行深拷贝
            copy.deviceIdList = this.deviceIdList.stream()
                    // 调用深拷贝构造函数
                    .map(DeviceIdListDTO::new)
                    .collect(Collectors.toList());
        }
        return copy;
    }

    @NoArgsConstructor
    @Data
    public static class DeviceIdListDTO {
        @JsonProperty("deviceId")
        private String deviceId;
        @JsonProperty("channelId")
        private String channelId;
        @JsonProperty("cloudRecordSaveDays")
        private Integer cloudRecordSaveDays;
        @JsonProperty("ossServerId")
        private Integer ossServerId;

        // 添加深拷贝构造函数
        public DeviceIdListDTO(DeviceIdListDTO original) {
            this.deviceId = original.deviceId;
            this.channelId = original.channelId;
            this.cloudRecordSaveDays = original.cloudRecordSaveDays;
            this.ossServerId = original.ossServerId;
        }

    }



}
