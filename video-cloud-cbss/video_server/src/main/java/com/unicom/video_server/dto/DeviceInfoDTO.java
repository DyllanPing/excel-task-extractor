package com.unicom.video_server.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.unicom.video_server.entity.DeviceEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class DeviceInfoDTO {
    @JsonProperty("DeviceName")
    @Schema(description = "设备名称")
    private String deviceName;

    @JsonProperty("Manufacturer")
    @Schema(description = "制造商")
    private String manufacturer;

    @JsonProperty("DeviceType")
    @Schema(description = "设备类型")
    private String deviceType;

    @JsonProperty("SerialNumber")
    @Schema(description = "设备序列号")
    private String serialNumber;

    @JsonProperty("IpAddr")
    @Schema(description = "设备 IP 地址")
    private String ipAddr;

    @JsonProperty("ChannelInfo")
    @Schema(description = "通道信息列表")
    private List<ChannelInfo> channelInfo;

    @JsonProperty("DeviceVersion")
    private DeviceVersion deviceVersion;

    public static DeviceEntity convertToEntity(DeviceInfoDTO deviceInfo) {
        DeviceEntity deviceEntity = new DeviceEntity();
        deviceEntity.setDeviceName(deviceInfo.getDeviceName());
        deviceEntity.setManufacturer(deviceInfo.getManufacturer());
        deviceEntity.setDeviceType(deviceInfo.getDeviceType());
        deviceEntity.setSerialNumber(deviceInfo.getSerialNumber());
        deviceEntity.setIpAddr(deviceInfo.getIpAddr());
        DeviceVersion deviceVersion= deviceInfo.getDeviceVersion();
        if (deviceVersion != null) {
            deviceEntity.setSoftware(deviceVersion.getSoftware());
            deviceEntity.setUboot(deviceVersion.getUboot());
            deviceEntity.setKernel(deviceVersion.getKernel());
            deviceEntity.setHardware(deviceVersion.getHardware());
        }
        List<ChannelInfo> channelInfo1 = deviceInfo.getChannelInfo();
        if (channelInfo1!= null && channelInfo1.size()>0) {
            ChannelInfo channelInfo2 = channelInfo1.get(0);
            deviceEntity.setDeviceId(channelInfo2.getDeviceId());
            deviceEntity.setUuid(channelInfo2.getUuid());
            deviceEntity.setChannelId(channelInfo2.getChannelId());
        }
        return deviceEntity;
    }
}
@Data
 class DeviceVersion {
    @JsonProperty("Software")
    private String software;
    @JsonProperty("Uboot")
    private String uboot;
    @JsonProperty("Kernel")
    private String kernel;
    @JsonProperty("Hardware")
    private String hardware;
}
@Data
class ChannelInfo {
    @JsonProperty("ChannelId")
    @Schema(description = "通道 ID")
    private Integer channelId;
    @JsonProperty("UUID")
    @Schema(description = "通用唯一识别码")
    private String uuid;
    @JsonProperty("DeviceId")
    @Schema(description = "设备 ID")
    private String deviceId;
    @Schema(description = "中台ID")
    private String id;
}
//package com.unicom.video_server.dto;
//
//        import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
//        import com.fasterxml.jackson.annotation.JsonProperty;
//        import com.unicom.video_server.entity.DeviceEntity;
//        import io.swagger.v3.oas.annotations.media.Schema;
//        import lombok.Data;
//
//        import java.util.List;
//
//@JsonIgnoreProperties(ignoreUnknown = true)
//@Data
//public class DeviceInfoDTO {
//    @JsonProperty("DeviceName")
//    @Schema(description = "设备名称")
//    private String deviceName;
//
//    @JsonProperty("Manufacturer")
//    @Schema(description = "制造商")
//    private String manufacturer;
//
//    @JsonProperty("DeviceType")
//    @Schema(description = "设备类型")
//    private String deviceType;
//
//    @JsonProperty("SerialNumber")
//    @Schema(description = "设备序列号")
//    private String serialNumber;
//
//    @JsonProperty("IpAddr")
//    @Schema(description = "设备 IP 地址")
//    private String ipAddr;
//
//    @JsonProperty("ChannelInfo")
//    @Schema(description = "通道信息列表")
//    private List<ChannelInfo> channelInfo;
//
//    @JsonProperty("DeviceVersion")
//    private DeviceVersion deviceVersion;
//
//    public static DeviceEntity convertToEntity(DeviceInfoDTO deviceInfo) {
//        DeviceEntity deviceEntity = new DeviceEntity();
//        deviceEntity.setDeviceName(deviceInfo.getDeviceName());
//        deviceEntity.setManufacturer(deviceInfo.getManufacturer());
//        deviceEntity.setDeviceType(deviceInfo.getDeviceType());
//        deviceEntity.setSerialNumber(deviceInfo.getSerialNumber());
//        deviceEntity.setIpAddr(deviceInfo.getIpAddr());
//        DeviceVersion deviceVersion= deviceInfo.getDeviceVersion();
//        if (deviceVersion != null) {
//            deviceEntity.setSoftware(deviceVersion.getSoftware());
//            deviceEntity.setUboot(deviceVersion.getUboot());
//            deviceEntity.setKernel(deviceVersion.getKernel());
//            deviceEntity.setHardware(deviceVersion.getHardware());
//        }
//        List<ChannelInfo> channelInfo1 = deviceInfo.getChannelInfo();
//        if (channelInfo1!= null && channelInfo1.size()>0) {
//            ChannelInfo channelInfo2 = channelInfo1.get(0);
//            deviceEntity.setDeviceId(channelInfo2.getDeviceId());
//            deviceEntity.setUuid(channelInfo2.getUuid());
//            deviceEntity.setChannelId(channelInfo2.getChannelId());
//        }
//        return deviceEntity;
//    }
//}
//@Data
//class DeviceVersion {
//    @JsonProperty("Software")
//    private String software;
//    @JsonProperty("Uboot")
//    private String uboot;
//    @JsonProperty("Kernel")
//    private String kernel;
//    @JsonProperty("Hardware")
//    private String hardware;
//}
//@Data
//class ChannelInfo {
//    @JsonProperty("ChannelId")
//    @Schema(description = "通道 ID")
//    private Integer channelId;
//    @JsonProperty("UUID")
//    @Schema(description = "通用唯一识别码")
//    private String uuid;
//    @JsonProperty("DeviceId")
//    @Schema(description = "设备 ID")
//    private String deviceId;
//}
//package com.unicom.video_server.dto;
//
//        import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
//        import com.fasterxml.jackson.annotation.JsonProperty;
//        import com.unicom.video_server.entity.DeviceEntity;
//        import io.swagger.v3.oas.annotations.media.Schema;
//        import lombok.Data;
//
//        import java.util.List;
//
//@JsonIgnoreProperties(ignoreUnknown = true)
//@Data
//public class DeviceInfoDTO {
//    @JsonProperty("DeviceName")
//    @Schema(description = "设备名称")
//    private String deviceName;
//
//    @JsonProperty("Manufacturer")
//    @Schema(description = "制造商")
//    private String manufacturer;
//
//    @JsonProperty("DeviceType")
//    @Schema(description = "设备类型")
//    private String deviceType;
//
//    @JsonProperty("SerialNumber")
//    @Schema(description = "设备序列号")
//    private String serialNumber;
//
//    @JsonProperty("IpAddr")
//    @Schema(description = "设备 IP 地址")
//    private String ipAddr;
//
//    @JsonProperty("ChannelInfo")
//    @Schema(description = "通道信息列表")
//    private List<ChannelInfo> channelInfo;
//
//    @JsonProperty("DeviceVersion")
//    private DeviceVersion deviceVersion;
//
//    public static DeviceEntity convertToEntity(DeviceInfoDTO deviceInfo) {
//        DeviceEntity deviceEntity = new DeviceEntity();
//        deviceEntity.setDeviceName(deviceInfo.getDeviceName());
//        deviceEntity.setManufacturer(deviceInfo.getManufacturer());
//        deviceEntity.setDeviceType(deviceInfo.getDeviceType());
//        deviceEntity.setSerialNumber(deviceInfo.getSerialNumber());
//        deviceEntity.setIpAddr(deviceInfo.getIpAddr());
//        DeviceVersion deviceVersion= deviceInfo.getDeviceVersion();
//        if (deviceVersion != null) {
//            deviceEntity.setSoftware(deviceVersion.getSoftware());
//            deviceEntity.setUboot(deviceVersion.getUboot());
//            deviceEntity.setKernel(deviceVersion.getKernel());
//            deviceEntity.setHardware(deviceVersion.getHardware());
//        }
//        List<ChannelInfo> channelInfo1 = deviceInfo.getChannelInfo();
//        if (channelInfo1!= null && channelInfo1.size()>0) {
//            ChannelInfo channelInfo2 = channelInfo1.get(0);
//            deviceEntity.setDeviceId(channelInfo2.getDeviceId());
//            deviceEntity.setUuid(channelInfo2.getUuid());
//            deviceEntity.setChannelId(channelInfo2.getChannelId());
//        }
//        return deviceEntity;
//    }
//}
//@Data
//class DeviceVersion {
//    @JsonProperty("Software")
//    private String software;
//    @JsonProperty("Uboot")
//    private String uboot;
//    @JsonProperty("Kernel")
//    private String kernel;
//    @JsonProperty("Hardware")
//    private String hardware;
//}
//@Data
//class ChannelInfo {
//    @JsonProperty("ChannelId")
//    @Schema(description = "通道 ID")
//    private Integer channelId;
//    @JsonProperty("UUID")
//    @Schema(description = "通用唯一识别码")
//    private String uuid;
//    @JsonProperty("DeviceId")
//    @Schema(description = "设备 ID")
//    private String deviceId;
//}
//package com.unicom.video_server.dto;
//
//        import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
//        import com.fasterxml.jackson.annotation.JsonProperty;
//        import com.unicom.video_server.entity.DeviceEntity;
//        import io.swagger.v3.oas.annotations.media.Schema;
//        import lombok.Data;
//
//        import java.util.List;
//
//@JsonIgnoreProperties(ignoreUnknown = true)
//@Data
//public class DeviceInfoDTO {
//    @JsonProperty("DeviceName")
//    @Schema(description = "设备名称")
//    private String deviceName;
//
//    @JsonProperty("Manufacturer")
//    @Schema(description = "制造商")
//    private String manufacturer;
//
//    @JsonProperty("DeviceType")
//    @Schema(description = "设备类型")
//    private String deviceType;
//
//    @JsonProperty("SerialNumber")
//    @Schema(description = "设备序列号")
//    private String serialNumber;
//
//    @JsonProperty("IpAddr")
//    @Schema(description = "设备 IP 地址")
//    private String ipAddr;
//
//    @JsonProperty("ChannelInfo")
//    @Schema(description = "通道信息列表")
//    private List<ChannelInfo> channelInfo;
//
//    @JsonProperty("DeviceVersion")
//    private DeviceVersion deviceVersion;
//
//    public static DeviceEntity convertToEntity(DeviceInfoDTO deviceInfo) {
//        DeviceEntity deviceEntity = new DeviceEntity();
//        deviceEntity.setDeviceName(deviceInfo.getDeviceName());
//        deviceEntity.setManufacturer(deviceInfo.getManufacturer());
//        deviceEntity.setDeviceType(deviceInfo.getDeviceType());
//        deviceEntity.setSerialNumber(deviceInfo.getSerialNumber());
//        deviceEntity.setIpAddr(deviceInfo.getIpAddr());
//        DeviceVersion deviceVersion= deviceInfo.getDeviceVersion();
//        if (deviceVersion != null) {
//            deviceEntity.setSoftware(deviceVersion.getSoftware());
//            deviceEntity.setUboot(deviceVersion.getUboot());
//            deviceEntity.setKernel(deviceVersion.getKernel());
//            deviceEntity.setHardware(deviceVersion.getHardware());
//        }
//        List<ChannelInfo> channelInfo1 = deviceInfo.getChannelInfo();
//        if (channelInfo1!= null && channelInfo1.size()>0) {
//            ChannelInfo channelInfo2 = channelInfo1.get(0);
//            deviceEntity.setDeviceId(channelInfo2.getDeviceId());
//            deviceEntity.setUuid(channelInfo2.getUuid());
//            deviceEntity.setChannelId(channelInfo2.getChannelId());
//        }
//        return deviceEntity;
//    }
//}
//@Data
//class DeviceVersion {
//    @JsonProperty("Software")
//    private String software;
//    @JsonProperty("Uboot")
//    private String uboot;
//    @JsonProperty("Kernel")
//    private String kernel;
//    @JsonProperty("Hardware")
//    private String hardware;
//}
//@Data
//class ChannelInfo {
//    @JsonProperty("ChannelId")
//    @Schema(description = "通道 ID")
//    private Integer channelId;
//    @JsonProperty("UUID")
//    @Schema(description = "通用唯一识别码")
//    private String uuid;
//    @JsonProperty("DeviceId")
//    @Schema(description = "设备 ID")
//    private String deviceId;
//}
//package com.unicom.video_server.dto;
//
//        import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
//        import com.fasterxml.jackson.annotation.JsonProperty;
//        import com.unicom.video_server.entity.DeviceEntity;
//        import io.swagger.v3.oas.annotations.media.Schema;
//        import lombok.Data;
//
//        import java.util.List;
//
//@JsonIgnoreProperties(ignoreUnknown = true)
//@Data
//public class DeviceInfoDTO {
//    @JsonProperty("DeviceName")
//    @Schema(description = "设备名称")
//    private String deviceName;
//
//    @JsonProperty("Manufacturer")
//    @Schema(description = "制造商")
//    private String manufacturer;
//
//    @JsonProperty("DeviceType")
//    @Schema(description = "设备类型")
//    private String deviceType;
//
//    @JsonProperty("SerialNumber")
//    @Schema(description = "设备序列号")
//    private String serialNumber;
//
//    @JsonProperty("IpAddr")
//    @Schema(description = "设备 IP 地址")
//    private String ipAddr;
//
//    @JsonProperty("ChannelInfo")
//    @Schema(description = "通道信息列表")
//    private List<ChannelInfo> channelInfo;
//
//    @JsonProperty("DeviceVersion")
//    private DeviceVersion deviceVersion;
//
//    public static DeviceEntity convertToEntity(DeviceInfoDTO deviceInfo) {
//        DeviceEntity deviceEntity = new DeviceEntity();
//        deviceEntity.setDeviceName(deviceInfo.getDeviceName());
//        deviceEntity.setManufacturer(deviceInfo.getManufacturer());
//        deviceEntity.setDeviceType(deviceInfo.getDeviceType());
//        deviceEntity.setSerialNumber(deviceInfo.getSerialNumber());
//        deviceEntity.setIpAddr(deviceInfo.getIpAddr());
//        DeviceVersion deviceVersion= deviceInfo.getDeviceVersion();
//        if (deviceVersion != null) {
//            deviceEntity.setSoftware(deviceVersion.getSoftware());
//            deviceEntity.setUboot(deviceVersion.getUboot());
//            deviceEntity.setKernel(deviceVersion.getKernel());
//            deviceEntity.setHardware(deviceVersion.getHardware());
//        }
//        List<ChannelInfo> channelInfo1 = deviceInfo.getChannelInfo();
//        if (channelInfo1!= null && channelInfo1.size()>0) {
//            ChannelInfo channelInfo2 = channelInfo1.get(0);
//            deviceEntity.setDeviceId(channelInfo2.getDeviceId());
//            deviceEntity.setUuid(channelInfo2.getUuid());
//            deviceEntity.setChannelId(channelInfo2.getChannelId());
//        }
//        return deviceEntity;
//    }
//}
//@Data
//class DeviceVersion {
//    @JsonProperty("Software")
//    private String software;
//    @JsonProperty("Uboot")
//    private String uboot;
//    @JsonProperty("Kernel")
//    private String kernel;
//    @JsonProperty("Hardware")
//    private String hardware;
//}
//@Data
//class ChannelInfo {
//    @JsonProperty("ChannelId")
//    @Schema(description = "通道 ID")
//    private Integer channelId;
//    @JsonProperty("UUID")
//    @Schema(description = "通用唯一识别码")
//    private String uuid;
//    @JsonProperty("DeviceId")
//    @Schema(description = "设备 ID")
//    private String deviceId;
//}
//package com.unicom.video_server.dto;
//
//        import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
//        import com.fasterxml.jackson.annotation.JsonProperty;
//        import com.unicom.video_server.entity.DeviceEntity;
//        import io.swagger.v3.oas.annotations.media.Schema;
//        import lombok.Data;
//
//        import java.util.List;
//
//@JsonIgnoreProperties(ignoreUnknown = true)
//@Data
//public class DeviceInfoDTO {
//    @JsonProperty("DeviceName")
//    @Schema(description = "设备名称")
//    private String deviceName;
//
//    @JsonProperty("Manufacturer")
//    @Schema(description = "制造商")
//    private String manufacturer;
//
//    @JsonProperty("DeviceType")
//    @Schema(description = "设备类型")
//    private String deviceType;
//
//    @JsonProperty("SerialNumber")
//    @Schema(description = "设备序列号")
//    private String serialNumber;
//
//    @JsonProperty("IpAddr")
//    @Schema(description = "设备 IP 地址")
//    private String ipAddr;
//
//    @JsonProperty("ChannelInfo")
//    @Schema(description = "通道信息列表")
//    private List<ChannelInfo> channelInfo;
//
//    @JsonProperty("DeviceVersion")
//    private DeviceVersion deviceVersion;
//
//    public static DeviceEntity convertToEntity(DeviceInfoDTO deviceInfo) {
//        DeviceEntity deviceEntity = new DeviceEntity();
//        deviceEntity.setDeviceName(deviceInfo.getDeviceName());
//        deviceEntity.setManufacturer(deviceInfo.getManufacturer());
//        deviceEntity.setDeviceType(deviceInfo.getDeviceType());
//        deviceEntity.setSerialNumber(deviceInfo.getSerialNumber());
//        deviceEntity.setIpAddr(deviceInfo.getIpAddr());
//        DeviceVersion deviceVersion= deviceInfo.getDeviceVersion();
//        if (deviceVersion != null) {
//            deviceEntity.setSoftware(deviceVersion.getSoftware());
//            deviceEntity.setUboot(deviceVersion.getUboot());
//            deviceEntity.setKernel(deviceVersion.getKernel());
//            deviceEntity.setHardware(deviceVersion.getHardware());
//        }
//        List<ChannelInfo> channelInfo1 = deviceInfo.getChannelInfo();
//        if (channelInfo1!= null && channelInfo1.size()>0) {
//            ChannelInfo channelInfo2 = channelInfo1.get(0);
//            deviceEntity.setDeviceId(channelInfo2.getDeviceId());
//            deviceEntity.setUuid(channelInfo2.getUuid());
//            deviceEntity.setChannelId(channelInfo2.getChannelId());
//        }
//        return deviceEntity;
//    }
//}
//@Data
//class DeviceVersion {
//    @JsonProperty("Software")
//    private String software;
//    @JsonProperty("Uboot")
//    private String uboot;
//    @JsonProperty("Kernel")
//    private String kernel;
//    @JsonProperty("Hardware")
//    private String hardware;
//}
//@Data
//class ChannelInfo {
//    @JsonProperty("ChannelId")
//    @Schema(description = "通道 ID")
//    private Integer channelId;
//    @JsonProperty("UUID")
//    @Schema(description = "通用唯一识别码")
//    private String uuid;
//    @JsonProperty("DeviceId")
//    @Schema(description = "设备 ID")
//    private String deviceId;
//}
//package com.unicom.video_server.dto;
//
//        import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
//        import com.fasterxml.jackson.annotation.JsonProperty;
//        import com.unicom.video_server.entity.DeviceEntity;
//        import io.swagger.v3.oas.annotations.media.Schema;
//        import lombok.Data;
//
//        import java.util.List;
//
//@JsonIgnoreProperties(ignoreUnknown = true)
//@Data
//public class DeviceInfoDTO {
//    @JsonProperty("DeviceName")
//    @Schema(description = "设备名称")
//    private String deviceName;
//
//    @JsonProperty("Manufacturer")
//    @Schema(description = "制造商")
//    private String manufacturer;
//
//    @JsonProperty("DeviceType")
//    @Schema(description = "设备类型")
//    private String deviceType;
//
//    @JsonProperty("SerialNumber")
//    @Schema(description = "设备序列号")
//    private String serialNumber;
//
//    @JsonProperty("IpAddr")
//    @Schema(description = "设备 IP 地址")
//    private String ipAddr;
//
//    @JsonProperty("ChannelInfo")
//    @Schema(description = "通道信息列表")
//    private List<ChannelInfo> channelInfo;
//
//    @JsonProperty("DeviceVersion")
//    private DeviceVersion deviceVersion;
//
//    public static DeviceEntity convertToEntity(DeviceInfoDTO deviceInfo) {
//        DeviceEntity deviceEntity = new DeviceEntity();
//        deviceEntity.setDeviceName(deviceInfo.getDeviceName());
//        deviceEntity.setManufacturer(deviceInfo.getManufacturer());
//        deviceEntity.setDeviceType(deviceInfo.getDeviceType());
//        deviceEntity.setSerialNumber(deviceInfo.getSerialNumber());
//        deviceEntity.setIpAddr(deviceInfo.getIpAddr());
//        DeviceVersion deviceVersion= deviceInfo.getDeviceVersion();
//        if (deviceVersion != null) {
//            deviceEntity.setSoftware(deviceVersion.getSoftware());
//            deviceEntity.setUboot(deviceVersion.getUboot());
//            deviceEntity.setKernel(deviceVersion.getKernel());
//            deviceEntity.setHardware(deviceVersion.getHardware());
//        }
//        List<ChannelInfo> channelInfo1 = deviceInfo.getChannelInfo();
//        if (channelInfo1!= null && channelInfo1.size()>0) {
//            ChannelInfo channelInfo2 = channelInfo1.get(0);
//            deviceEntity.setDeviceId(channelInfo2.getDeviceId());
//            deviceEntity.setUuid(channelInfo2.getUuid());
//            deviceEntity.setChannelId(channelInfo2.getChannelId());
//        }
//        return deviceEntity;
//    }
//}
//@Data
//class DeviceVersion {
//    @JsonProperty("Software")
//    private String software;
//    @JsonProperty("Uboot")
//    private String uboot;
//    @JsonProperty("Kernel")
//    private String kernel;
//    @JsonProperty("Hardware")
//    private String hardware;
//}
//@Data
//class ChannelInfo {
//    @JsonProperty("ChannelId")
//    @Schema(description = "通道 ID")
//    private Integer channelId;
//    @JsonProperty("UUID")
//    @Schema(description = "通用唯一识别码")
//    private String uuid;
//    @JsonProperty("DeviceId")
//    @Schema(description = "设备 ID")
//    private String deviceId;
//}
//package com.unicom.video_server.dto;
//
//        import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
//        import com.fasterxml.jackson.annotation.JsonProperty;
//        import com.unicom.video_server.entity.DeviceEntity;
//        import io.swagger.v3.oas.annotations.media.Schema;
//        import lombok.Data;
//
//        import java.util.List;
//
//@JsonIgnoreProperties(ignoreUnknown = true)
//@Data
//public class DeviceInfoDTO {
//    @JsonProperty("DeviceName")
//    @Schema(description = "设备名称")
//    private String deviceName;
//
//    @JsonProperty("Manufacturer")
//    @Schema(description = "制造商")
//    private String manufacturer;
//
//    @JsonProperty("DeviceType")
//    @Schema(description = "设备类型")
//    private String deviceType;
//
//    @JsonProperty("SerialNumber")
//    @Schema(description = "设备序列号")
//    private String serialNumber;
//
//    @JsonProperty("IpAddr")
//    @Schema(description = "设备 IP 地址")
//    private String ipAddr;
//
//    @JsonProperty("ChannelInfo")
//    @Schema(description = "通道信息列表")
//    private List<ChannelInfo> channelInfo;
//
//    @JsonProperty("DeviceVersion")
//    private DeviceVersion deviceVersion;
//
//    public static DeviceEntity convertToEntity(DeviceInfoDTO deviceInfo) {
//        DeviceEntity deviceEntity = new DeviceEntity();
//        deviceEntity.setDeviceName(deviceInfo.getDeviceName());
//        deviceEntity.setManufacturer(deviceInfo.getManufacturer());
//        deviceEntity.setDeviceType(deviceInfo.getDeviceType());
//        deviceEntity.setSerialNumber(deviceInfo.getSerialNumber());
//        deviceEntity.setIpAddr(deviceInfo.getIpAddr());
//        DeviceVersion deviceVersion= deviceInfo.getDeviceVersion();
//        if (deviceVersion != null) {
//            deviceEntity.setSoftware(deviceVersion.getSoftware());
//            deviceEntity.setUboot(deviceVersion.getUboot());
//            deviceEntity.setKernel(deviceVersion.getKernel());
//            deviceEntity.setHardware(deviceVersion.getHardware());
//        }
//        List<ChannelInfo> channelInfo1 = deviceInfo.getChannelInfo();
//        if (channelInfo1!= null && channelInfo1.size()>0) {
//            ChannelInfo channelInfo2 = channelInfo1.get(0);
//            deviceEntity.setDeviceId(channelInfo2.getDeviceId());
//            deviceEntity.setUuid(channelInfo2.getUuid());
//            deviceEntity.setChannelId(channelInfo2.getChannelId());
//        }
//        return deviceEntity;
//    }
//}
//@Data
//class DeviceVersion {
//    @JsonProperty("Software")
//    private String software;
//    @JsonProperty("Uboot")
//    private String uboot;
//    @JsonProperty("Kernel")
//    private String kernel;
//    @JsonProperty("Hardware")
//    private String hardware;
//}
//@Data
//class ChannelInfo {
//    @JsonProperty("ChannelId")
//    @Schema(description = "通道 ID")
//    private Integer channelId;
//    @JsonProperty("UUID")
//    @Schema(description = "通用唯一识别码")
//    private String uuid;
//    @JsonProperty("DeviceId")
//    @Schema(description = "设备 ID")
//    private String deviceId;
//}
//package com.unicom.video_server.dto;
//
//        import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
//        import com.fasterxml.jackson.annotation.JsonProperty;
//        import com.unicom.video_server.entity.DeviceEntity;
//        import io.swagger.v3.oas.annotations.media.Schema;
//        import lombok.Data;
//
//        import java.util.List;
//
//@JsonIgnoreProperties(ignoreUnknown = true)
//@Data
//public class DeviceInfoDTO {
//    @JsonProperty("DeviceName")
//    @Schema(description = "设备名称")
//    private String deviceName;
//
//    @JsonProperty("Manufacturer")
//    @Schema(description = "制造商")
//    private String manufacturer;
//
//    @JsonProperty("DeviceType")
//    @Schema(description = "设备类型")
//    private String deviceType;
//
//    @JsonProperty("SerialNumber")
//    @Schema(description = "设备序列号")
//    private String serialNumber;
//
//    @JsonProperty("IpAddr")
//    @Schema(description = "设备 IP 地址")
//    private String ipAddr;
//
//    @JsonProperty("ChannelInfo")
//    @Schema(description = "通道信息列表")
//    private List<ChannelInfo> channelInfo;
//
//    @JsonProperty("DeviceVersion")
//    private DeviceVersion deviceVersion;
//
//    public static DeviceEntity convertToEntity(DeviceInfoDTO deviceInfo) {
//        DeviceEntity deviceEntity = new DeviceEntity();
//        deviceEntity.setDeviceName(deviceInfo.getDeviceName());
//        deviceEntity.setManufacturer(deviceInfo.getManufacturer());
//        deviceEntity.setDeviceType(deviceInfo.getDeviceType());
//        deviceEntity.setSerialNumber(deviceInfo.getSerialNumber());
//        deviceEntity.setIpAddr(deviceInfo.getIpAddr());
//        DeviceVersion deviceVersion= deviceInfo.getDeviceVersion();
//        if (deviceVersion != null) {
//            deviceEntity.setSoftware(deviceVersion.getSoftware());
//            deviceEntity.setUboot(deviceVersion.getUboot());
//            deviceEntity.setKernel(deviceVersion.getKernel());
//            deviceEntity.setHardware(deviceVersion.getHardware());
//        }
//        List<ChannelInfo> channelInfo1 = deviceInfo.getChannelInfo();
//        if (channelInfo1!= null && channelInfo1.size()>0) {
//            ChannelInfo channelInfo2 = channelInfo1.get(0);
//            deviceEntity.setDeviceId(channelInfo2.getDeviceId());
//            deviceEntity.setUuid(channelInfo2.getUuid());
//            deviceEntity.setChannelId(channelInfo2.getChannelId());
//        }
//        return deviceEntity;
//    }
//}
//@Data
//class DeviceVersion {
//    @JsonProperty("Software")
//    private String software;
//    @JsonProperty("Uboot")
//    private String uboot;
//    @JsonProperty("Kernel")
//    private String kernel;
//    @JsonProperty("Hardware")
//    private String hardware;
//}
//@Data
//class ChannelInfo {
//    @JsonProperty("ChannelId")
//    @Schema(description = "通道 ID")
//    private Integer channelId;
//    @JsonProperty("UUID")
//    @Schema(description = "通用唯一识别码")
//    private String uuid;
//    @JsonProperty("DeviceId")
//    @Schema(description = "设备 ID")
//    private String deviceId;
//}//package com.unicom.video_server.dto;
////
////        import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
////        import com.fasterxml.jackson.annotation.JsonProperty;
////        import com.unicom.video_server.entity.DeviceEntity;
////        import io.swagger.v3.oas.annotations.media.Schema;
////        import lombok.Data;
////
////        import java.util.List;
////
////@JsonIgnoreProperties(ignoreUnknown = true)
////@Data
////public class DeviceInfoDTO {
////    @JsonProperty("DeviceName")
////    @Schema(description = "设备名称")
////    private String deviceName;
////
////    @JsonProperty("Manufacturer")
////    @Schema(description = "制造商")
////    private String manufacturer;
////
////    @JsonProperty("DeviceType")
////    @Schema(description = "设备类型")
////    private String deviceType;
////
////    @JsonProperty("SerialNumber")
////    @Schema(description = "设备序列号")
////    private String serialNumber;
////
////    @JsonProperty("IpAddr")
////    @Schema(description = "设备 IP 地址")
////    private String ipAddr;
////
////    @JsonProperty("ChannelInfo")
////    @Schema(description = "通道信息列表")
////    private List<ChannelInfo> channelInfo;
////
////    @JsonProperty("DeviceVersion")
////    private DeviceVersion deviceVersion;
////
////    public static DeviceEntity convertToEntity(DeviceInfoDTO deviceInfo) {
////        DeviceEntity deviceEntity = new DeviceEntity();
////        deviceEntity.setDeviceName(deviceInfo.getDeviceName());
////        deviceEntity.setManufacturer(deviceInfo.getManufacturer());
////        deviceEntity.setDeviceType(deviceInfo.getDeviceType());
////        deviceEntity.setSerialNumber(deviceInfo.getSerialNumber());
////        deviceEntity.setIpAddr(deviceInfo.getIpAddr());
////        DeviceVersion deviceVersion= deviceInfo.getDeviceVersion();
////        if (deviceVersion != null) {
////            deviceEntity.setSoftware(deviceVersion.getSoftware());
////            deviceEntity.setUboot(deviceVersion.getUboot());
////            deviceEntity.setKernel(deviceVersion.getKernel());
////            deviceEntity.setHardware(deviceVersion.getHardware());
////        }
////        List<ChannelInfo> channelInfo1 = deviceInfo.getChannelInfo();
////        if (channelInfo1!= null && channelInfo1.size()>0) {
////            ChannelInfo channelInfo2 = channelInfo1.get(0);
////            deviceEntity.setDeviceId(channelInfo2.getDeviceId());
////            deviceEntity.setUuid(channelInfo2.getUuid());
////            deviceEntity.setChannelId(channelInfo2.getChannelId());
////        }
////        return deviceEntity;
////    }
////}
////@Data
////class DeviceVersion {
////    @JsonProperty("Software")
////    private String software;
////    @JsonProperty("Uboot")
////    private String uboot;
////    @JsonProperty("Kernel")
////    private String kernel;
////    @JsonProperty("Hardware")
////    private String hardware;
////}
////@Data
////class ChannelInfo {
////    @JsonProperty("ChannelId")
////    @Schema(description = "通道 ID")
////    private Integer channelId;
////    @JsonProperty("UUID")
////    @Schema(description = "通用唯一识别码")
////    private String uuid;
////    @JsonProperty("DeviceId")
////    @Schema(description = "设备 ID")
////    private String deviceId;
////}
////package com.unicom.video_server.dto;
////
////        import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
////        import com.fasterxml.jackson.annotation.JsonProperty;
////        import com.unicom.video_server.entity.DeviceEntity;
////        import io.swagger.v3.oas.annotations.media.Schema;
////        import lombok.Data;
////
////        import java.util.List;
////
////@JsonIgnoreProperties(ignoreUnknown = true)
////@Data
////public class DeviceInfoDTO {
////    @JsonProperty("DeviceName")
////    @Schema(description = "设备名称")
////    private String deviceName;
////
////    @JsonProperty("Manufacturer")
////    @Schema(description = "制造商")
////    private String manufacturer;
////
////    @JsonProperty("DeviceType")
////    @Schema(description = "设备类型")
////    private String deviceType;
////
////    @JsonProperty("SerialNumber")
////    @Schema(description = "设备序列号")
////    private String serialNumber;
////
////    @JsonProperty("IpAddr")
////    @Schema(description = "设备 IP 地址")
////    private String ipAddr;
////
////    @JsonProperty("ChannelInfo")
////    @Schema(description = "通道信息列表")
////    private List<ChannelInfo> channelInfo;
////
////    @JsonProperty("DeviceVersion")
////    private DeviceVersion deviceVersion;
////
////    public static DeviceEntity convertToEntity(DeviceInfoDTO deviceInfo) {
////        DeviceEntity deviceEntity = new DeviceEntity();
////        deviceEntity.setDeviceName(deviceInfo.getDeviceName());
////        deviceEntity.setManufacturer(deviceInfo.getManufacturer());
////        deviceEntity.setDeviceType(deviceInfo.getDeviceType());
////        deviceEntity.setSerialNumber(deviceInfo.getSerialNumber());
////        deviceEntity.setIpAddr(deviceInfo.getIpAddr());
////        DeviceVersion deviceVersion= deviceInfo.getDeviceVersion();
////        if (deviceVersion != null) {
////            deviceEntity.setSoftware(deviceVersion.getSoftware());
////            deviceEntity.setUboot(deviceVersion.getUboot());
////            deviceEntity.setKernel(deviceVersion.getKernel());
////            deviceEntity.setHardware(deviceVersion.getHardware());
////        }
////        List<ChannelInfo> channelInfo1 = deviceInfo.getChannelInfo();
////        if (channelInfo1!= null && channelInfo1.size()>0) {
////            ChannelInfo channelInfo2 = channelInfo1.get(0);
////            deviceEntity.setDeviceId(channelInfo2.getDeviceId());
////            deviceEntity.setUuid(channelInfo2.getUuid());
////            deviceEntity.setChannelId(channelInfo2.getChannelId());
////        }
////        return deviceEntity;
////    }
////}
////@Data
////class DeviceVersion {
////    @JsonProperty("Software")
////    private String software;
////    @JsonProperty("Uboot")
////    private String uboot;
////    @JsonProperty("Kernel")
////    private String kernel;
////    @JsonProperty("Hardware")
////    private String hardware;
////}
////@Data
////class ChannelInfo {
////    @JsonProperty("ChannelId")
////    @Schema(description = "通道 ID")
////    private Integer channelId;
////    @JsonProperty("UUID")
////    @Schema(description = "通用唯一识别码")
////    private String uuid;
////    @JsonProperty("DeviceId")
////    @Schema(description = "设备 ID")
////    private String deviceId;
////}//package com.unicom.video_server.dto;
////
////        import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
////        import com.fasterxml.jackson.annotation.JsonProperty;
////        import com.unicom.video_server.entity.DeviceEntity;
////        import io.swagger.v3.oas.annotations.media.Schema;
////        import lombok.Data;
////
////        import java.util.List;
////
////@JsonIgnoreProperties(ignoreUnknown = true)
////@Data
////public class DeviceInfoDTO {
////    @JsonProperty("DeviceName")
////    @Schema(description = "设备名称")
////    private String deviceName;
////
////    @JsonProperty("Manufacturer")
////    @Schema(description = "制造商")
////    private String manufacturer;
////
////    @JsonProperty("DeviceType")
////    @Schema(description = "设备类型")
////    private String deviceType;
////
////    @JsonProperty("SerialNumber")
////    @Schema(description = "设备序列号")
////    private String serialNumber;
////
////    @JsonProperty("IpAddr")
////    @Schema(description = "设备 IP 地址")
////    private String ipAddr;
////
////    @JsonProperty("ChannelInfo")
////    @Schema(description = "通道信息列表")
////    private List<ChannelInfo> channelInfo;
////
////    @JsonProperty("DeviceVersion")
////    private DeviceVersion deviceVersion;
////
////    public static DeviceEntity convertToEntity(DeviceInfoDTO deviceInfo) {
////        DeviceEntity deviceEntity = new DeviceEntity();
////        deviceEntity.setDeviceName(deviceInfo.getDeviceName());
////        deviceEntity.setManufacturer(deviceInfo.getManufacturer());
////        deviceEntity.setDeviceType(deviceInfo.getDeviceType());
////        deviceEntity.setSerialNumber(deviceInfo.getSerialNumber());
////        deviceEntity.setIpAddr(deviceInfo.getIpAddr());
////        DeviceVersion deviceVersion= deviceInfo.getDeviceVersion();
////        if (deviceVersion != null) {
////            deviceEntity.setSoftware(deviceVersion.getSoftware());
////            deviceEntity.setUboot(deviceVersion.getUboot());
////            deviceEntity.setKernel(deviceVersion.getKernel());
////            deviceEntity.setHardware(deviceVersion.getHardware());
////        }
////        List<ChannelInfo> channelInfo1 = deviceInfo.getChannelInfo();
////        if (channelInfo1!= null && channelInfo1.size()>0) {
////            ChannelInfo channelInfo2 = channelInfo1.get(0);
////            deviceEntity.setDeviceId(channelInfo2.getDeviceId());
////            deviceEntity.setUuid(channelInfo2.getUuid());
////            deviceEntity.setChannelId(channelInfo2.getChannelId());
////        }
////        return deviceEntity;
////    }
////}
////@Data
////class DeviceVersion {
////    @JsonProperty("Software")
////    private String software;
////    @JsonProperty("Uboot")
////    private String uboot;
////    @JsonProperty("Kernel")
////    private String kernel;
////    @JsonProperty("Hardware")
////    private String hardware;
////}
////@Data
////class ChannelInfo {
////    @JsonProperty("ChannelId")
////    @Schema(description = "通道 ID")
////    private Integer channelId;
////    @JsonProperty("UUID")
////    @Schema(description = "通用唯一识别码")
////    private String uuid;
////    @JsonProperty("DeviceId")
////    @Schema(description = "设备 ID")
////    private String deviceId;
////}
////package com.unicom.video_server.dto;
////
////        import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
////        import com.fasterxml.jackson.annotation.JsonProperty;
////        import com.unicom.video_server.entity.DeviceEntity;
////        import io.swagger.v3.oas.annotations.media.Schema;
////        import lombok.Data;
////
////        import java.util.List;
////
////@JsonIgnoreProperties(ignoreUnknown = true)
////@Data
////public class DeviceInfoDTO {
////    @JsonProperty("DeviceName")
////    @Schema(description = "设备名称")
////    private String deviceName;
////
////    @JsonProperty("Manufacturer")
////    @Schema(description = "制造商")
////    private String manufacturer;
////
////    @JsonProperty("DeviceType")
////    @Schema(description = "设备类型")
////    private String deviceType;
////
////    @JsonProperty("SerialNumber")
////    @Schema(description = "设备序列号")
////    private String serialNumber;
////
////    @JsonProperty("IpAddr")
////    @Schema(description = "设备 IP 地址")
////    private String ipAddr;
////
////    @JsonProperty("ChannelInfo")
////    @Schema(description = "通道信息列表")
////    private List<ChannelInfo> channelInfo;
////
////    @JsonProperty("DeviceVersion")
////    private DeviceVersion deviceVersion;
////
////    public static DeviceEntity convertToEntity(DeviceInfoDTO deviceInfo) {
////        DeviceEntity deviceEntity = new DeviceEntity();
////        deviceEntity.setDeviceName(deviceInfo.getDeviceName());
////        deviceEntity.setManufacturer(deviceInfo.getManufacturer());
////        deviceEntity.setDeviceType(deviceInfo.getDeviceType());
////        deviceEntity.setSerialNumber(deviceInfo.getSerialNumber());
////        deviceEntity.setIpAddr(deviceInfo.getIpAddr());
////        DeviceVersion deviceVersion= deviceInfo.getDeviceVersion();
////        if (deviceVersion != null) {
////            deviceEntity.setSoftware(deviceVersion.getSoftware());
////            deviceEntity.setUboot(deviceVersion.getUboot());
////            deviceEntity.setKernel(deviceVersion.getKernel());
////            deviceEntity.setHardware(deviceVersion.getHardware());
////        }
////        List<ChannelInfo> channelInfo1 = deviceInfo.getChannelInfo();
////        if (channelInfo1!= null && channelInfo1.size()>0) {
////            ChannelInfo channelInfo2 = channelInfo1.get(0);
////            deviceEntity.setDeviceId(channelInfo2.getDeviceId());
////            deviceEntity.setUuid(channelInfo2.getUuid());
////            deviceEntity.setChannelId(channelInfo2.getChannelId());
////        }
////        return deviceEntity;
////    }
////}
////@Data
////class DeviceVersion {
////    @JsonProperty("Software")
////    private String software;
////    @JsonProperty("Uboot")
////    private String uboot;
////    @JsonProperty("Kernel")
////    private String kernel;
////    @JsonProperty("Hardware")
////    private String hardware;
////}
////@Data
////class ChannelInfo {
////    @JsonProperty("ChannelId")
////    @Schema(description = "通道 ID")
////    private Integer channelId;
////    @JsonProperty("UUID")
////    @Schema(description = "通用唯一识别码")
////    private String uuid;
////    @JsonProperty("DeviceId")
////    @Schema(description = "设备 ID")
////    private String deviceId;
////}//package com.unicom.video_server.dto;
////
////        import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
////        import com.fasterxml.jackson.annotation.JsonProperty;
////        import com.unicom.video_server.entity.DeviceEntity;
////        import io.swagger.v3.oas.annotations.media.Schema;
////        import lombok.Data;
////
////        import java.util.List;
////
////@JsonIgnoreProperties(ignoreUnknown = true)
////@Data
////public class DeviceInfoDTO {
////    @JsonProperty("DeviceName")
////    @Schema(description = "设备名称")
////    private String deviceName;
////
////    @JsonProperty("Manufacturer")
////    @Schema(description = "制造商")
////    private String manufacturer;
////
////    @JsonProperty("DeviceType")
////    @Schema(description = "设备类型")
////    private String deviceType;
////
////    @JsonProperty("SerialNumber")
////    @Schema(description = "设备序列号")
////    private String serialNumber;
////
////    @JsonProperty("IpAddr")
////    @Schema(description = "设备 IP 地址")
////    private String ipAddr;
////
////    @JsonProperty("ChannelInfo")
////    @Schema(description = "通道信息列表")
////    private List<ChannelInfo> channelInfo;
////
////    @JsonProperty("DeviceVersion")
////    private DeviceVersion deviceVersion;
////
////    public static DeviceEntity convertToEntity(DeviceInfoDTO deviceInfo) {
////        DeviceEntity deviceEntity = new DeviceEntity();
////        deviceEntity.setDeviceName(deviceInfo.getDeviceName());
////        deviceEntity.setManufacturer(deviceInfo.getManufacturer());
////        deviceEntity.setDeviceType(deviceInfo.getDeviceType());
////        deviceEntity.setSerialNumber(deviceInfo.getSerialNumber());
////        deviceEntity.setIpAddr(deviceInfo.getIpAddr());
////        DeviceVersion deviceVersion= deviceInfo.getDeviceVersion();
////        if (deviceVersion != null) {
////            deviceEntity.setSoftware(deviceVersion.getSoftware());
////            deviceEntity.setUboot(deviceVersion.getUboot());
////            deviceEntity.setKernel(deviceVersion.getKernel());
////            deviceEntity.setHardware(deviceVersion.getHardware());
////        }
////        List<ChannelInfo> channelInfo1 = deviceInfo.getChannelInfo();
////        if (channelInfo1!= null && channelInfo1.size()>0) {
////            ChannelInfo channelInfo2 = channelInfo1.get(0);
////            deviceEntity.setDeviceId(channelInfo2.getDeviceId());
////            deviceEntity.setUuid(channelInfo2.getUuid());
////            deviceEntity.setChannelId(channelInfo2.getChannelId());
////        }
////        return deviceEntity;
////    }
////}
////@Data
////class DeviceVersion {
////    @JsonProperty("Software")
////    private String software;
////    @JsonProperty("Uboot")
////    private String uboot;
////    @JsonProperty("Kernel")
////    private String kernel;
////    @JsonProperty("Hardware")
////    private String hardware;
////}
////@Data
////class ChannelInfo {
////    @JsonProperty("ChannelId")
////    @Schema(description = "通道 ID")
////    private Integer channelId;
////    @JsonProperty("UUID")
////    @Schema(description = "通用唯一识别码")
////    private String uuid;
////    @JsonProperty("DeviceId")
////    @Schema(description = "设备 ID")
////    private String deviceId;
////}
////package com.unicom.video_server.dto;
////
////        import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
////        import com.fasterxml.jackson.annotation.JsonProperty;
////        import com.unicom.video_server.entity.DeviceEntity;
////        import io.swagger.v3.oas.annotations.media.Schema;
////        import lombok.Data;
////
////        import java.util.List;
////
////@JsonIgnoreProperties(ignoreUnknown = true)
////@Data
////public class DeviceInfoDTO {
////    @JsonProperty("DeviceName")
////    @Schema(description = "设备名称")
////    private String deviceName;
////
////    @JsonProperty("Manufacturer")
////    @Schema(description = "制造商")
////    private String manufacturer;
////
////    @JsonProperty("DeviceType")
////    @Schema(description = "设备类型")
////    private String deviceType;
////
////    @JsonProperty("SerialNumber")
////    @Schema(description = "设备序列号")
////    private String serialNumber;
////
////    @JsonProperty("IpAddr")
////    @Schema(description = "设备 IP 地址")
////    private String ipAddr;
////
////    @JsonProperty("ChannelInfo")
////    @Schema(description = "通道信息列表")
////    private List<ChannelInfo> channelInfo;
////
////    @JsonProperty("DeviceVersion")
////    private DeviceVersion deviceVersion;
////
////    public static DeviceEntity convertToEntity(DeviceInfoDTO deviceInfo) {
////        DeviceEntity deviceEntity = new DeviceEntity();
////        deviceEntity.setDeviceName(deviceInfo.getDeviceName());
////        deviceEntity.setManufacturer(deviceInfo.getManufacturer());
////        deviceEntity.setDeviceType(deviceInfo.getDeviceType());
////        deviceEntity.setSerialNumber(deviceInfo.getSerialNumber());
////        deviceEntity.setIpAddr(deviceInfo.getIpAddr());
////        DeviceVersion deviceVersion= deviceInfo.getDeviceVersion();
////        if (deviceVersion != null) {
////            deviceEntity.setSoftware(deviceVersion.getSoftware());
////            deviceEntity.setUboot(deviceVersion.getUboot());
////            deviceEntity.setKernel(deviceVersion.getKernel());
////            deviceEntity.setHardware(deviceVersion.getHardware());
////        }
////        List<ChannelInfo> channelInfo1 = deviceInfo.getChannelInfo();
////        if (channelInfo1!= null && channelInfo1.size()>0) {
////            ChannelInfo channelInfo2 = channelInfo1.get(0);
////            deviceEntity.setDeviceId(channelInfo2.getDeviceId());
////            deviceEntity.setUuid(channelInfo2.getUuid());
////            deviceEntity.setChannelId(channelInfo2.getChannelId());
////        }
////        return deviceEntity;
////    }
////}
////@Data
////class DeviceVersion {
////    @JsonProperty("Software")
////    private String software;
////    @JsonProperty("Uboot")
////    private String uboot;
////    @JsonProperty("Kernel")
////    private String kernel;
////    @JsonProperty("Hardware")
////    private String hardware;
////}
////@Data
////class ChannelInfo {
////    @JsonProperty("ChannelId")
////    @Schema(description = "通道 ID")
////    private Integer channelId;
////    @JsonProperty("UUID")
////    @Schema(description = "通用唯一识别码")
////    private String uuid;
////    @JsonProperty("DeviceId")
////    @Schema(description = "设备 ID")
////    private String deviceId;
////}//package com.unicom.video_server.dto;
////
////        import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
////        import com.fasterxml.jackson.annotation.JsonProperty;
////        import com.unicom.video_server.entity.DeviceEntity;
////        import io.swagger.v3.oas.annotations.media.Schema;
////        import lombok.Data;
////
////        import java.util.List;
////
////@JsonIgnoreProperties(ignoreUnknown = true)
////@Data
////public class DeviceInfoDTO {
////    @JsonProperty("DeviceName")
////    @Schema(description = "设备名称")
////    private String deviceName;
////
////    @JsonProperty("Manufacturer")
////    @Schema(description = "制造商")
////    private String manufacturer;
////
////    @JsonProperty("DeviceType")
////    @Schema(description = "设备类型")
////    private String deviceType;
////
////    @JsonProperty("SerialNumber")
////    @Schema(description = "设备序列号")
////    private String serialNumber;
////
////    @JsonProperty("IpAddr")
////    @Schema(description = "设备 IP 地址")
////    private String ipAddr;
////
////    @JsonProperty("ChannelInfo")
////    @Schema(description = "通道信息列表")
////    private List<ChannelInfo> channelInfo;
////
////    @JsonProperty("DeviceVersion")
////    private DeviceVersion deviceVersion;
////
////    public static DeviceEntity convertToEntity(DeviceInfoDTO deviceInfo) {
////        DeviceEntity deviceEntity = new DeviceEntity();
////        deviceEntity.setDeviceName(deviceInfo.getDeviceName());
////        deviceEntity.setManufacturer(deviceInfo.getManufacturer());
////        deviceEntity.setDeviceType(deviceInfo.getDeviceType());
////        deviceEntity.setSerialNumber(deviceInfo.getSerialNumber());
////        deviceEntity.setIpAddr(deviceInfo.getIpAddr());
////        DeviceVersion deviceVersion= deviceInfo.getDeviceVersion();
////        if (deviceVersion != null) {
////            deviceEntity.setSoftware(deviceVersion.getSoftware());
////            deviceEntity.setUboot(deviceVersion.getUboot());
////            deviceEntity.setKernel(deviceVersion.getKernel());
////            deviceEntity.setHardware(deviceVersion.getHardware());
////        }
////        List<ChannelInfo> channelInfo1 = deviceInfo.getChannelInfo();
////        if (channelInfo1!= null && channelInfo1.size()>0) {
////            ChannelInfo channelInfo2 = channelInfo1.get(0);
////            deviceEntity.setDeviceId(channelInfo2.getDeviceId());
////            deviceEntity.setUuid(channelInfo2.getUuid());
////            deviceEntity.setChannelId(channelInfo2.getChannelId());
////        }
////        return deviceEntity;
////    }
////}
////@Data
////class DeviceVersion {
////    @JsonProperty("Software")
////    private String software;
////    @JsonProperty("Uboot")
////    private String uboot;
////    @JsonProperty("Kernel")
////    private String kernel;
////    @JsonProperty("Hardware")
////    private String hardware;
////}
////@Data
////class ChannelInfo {
////    @JsonProperty("ChannelId")
////    @Schema(description = "通道 ID")
////    private Integer channelId;
////    @JsonProperty("UUID")
////    @Schema(description = "通用唯一识别码")
////    private String uuid;
////    @JsonProperty("DeviceId")
////    @Schema(description = "设备 ID")
////    private String deviceId;
////}
////package com.unicom.video_server.dto;
////
////        import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
////        import com.fasterxml.jackson.annotation.JsonProperty;
////        import com.unicom.video_server.entity.DeviceEntity;
////        import io.swagger.v3.oas.annotations.media.Schema;
////        import lombok.Data;
////
////        import java.util.List;
////
////@JsonIgnoreProperties(ignoreUnknown = true)
////@Data
////public class DeviceInfoDTO {
////    @JsonProperty("DeviceName")
////    @Schema(description = "设备名称")
////    private String deviceName;
////
////    @JsonProperty("Manufacturer")
////    @Schema(description = "制造商")
////    private String manufacturer;
////
////    @JsonProperty("DeviceType")
////    @Schema(description = "设备类型")
////    private String deviceType;
////
////    @JsonProperty("SerialNumber")
////    @Schema(description = "设备序列号")
////    private String serialNumber;
////
////    @JsonProperty("IpAddr")
////    @Schema(description = "设备 IP 地址")
////    private String ipAddr;
////
////    @JsonProperty("ChannelInfo")
////    @Schema(description = "通道信息列表")
////    private List<ChannelInfo> channelInfo;
////
////    @JsonProperty("DeviceVersion")
////    private DeviceVersion deviceVersion;
////
////    public static DeviceEntity convertToEntity(DeviceInfoDTO deviceInfo) {
////        DeviceEntity deviceEntity = new DeviceEntity();
////        deviceEntity.setDeviceName(deviceInfo.getDeviceName());
////        deviceEntity.setManufacturer(deviceInfo.getManufacturer());
////        deviceEntity.setDeviceType(deviceInfo.getDeviceType());
////        deviceEntity.setSerialNumber(deviceInfo.getSerialNumber());
////        deviceEntity.setIpAddr(deviceInfo.getIpAddr());
////        DeviceVersion deviceVersion= deviceInfo.getDeviceVersion();
////        if (deviceVersion != null) {
////            deviceEntity.setSoftware(deviceVersion.getSoftware());
////            deviceEntity.setUboot(deviceVersion.getUboot());
////            deviceEntity.setKernel(deviceVersion.getKernel());
////            deviceEntity.setHardware(deviceVersion.getHardware());
////        }
////        List<ChannelInfo> channelInfo1 = deviceInfo.getChannelInfo();
////        if (channelInfo1!= null && channelInfo1.size()>0) {
////            ChannelInfo channelInfo2 = channelInfo1.get(0);
////            deviceEntity.setDeviceId(channelInfo2.getDeviceId());
////            deviceEntity.setUuid(channelInfo2.getUuid());
////            deviceEntity.setChannelId(channelInfo2.getChannelId());
////        }
////        return deviceEntity;
////    }
////}
////@Data
////class DeviceVersion {
////    @JsonProperty("Software")
////    private String software;
////    @JsonProperty("Uboot")
////    private String uboot;
////    @JsonProperty("Kernel")
////    private String kernel;
////    @JsonProperty("Hardware")
////    private String hardware;
////}
////@Data
////class ChannelInfo {
////    @JsonProperty("ChannelId")
////    @Schema(description = "通道 ID")
////    private Integer channelId;
////    @JsonProperty("UUID")
////    @Schema(description = "通用唯一识别码")
////    private String uuid;
////    @JsonProperty("DeviceId")
////    @Schema(description = "设备 ID")
////    private String deviceId;
////}//package com.unicom.video_server.dto;
////
////        import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
////        import com.fasterxml.jackson.annotation.JsonProperty;
////        import com.unicom.video_server.entity.DeviceEntity;
////        import io.swagger.v3.oas.annotations.media.Schema;
////        import lombok.Data;
////
////        import java.util.List;
////
////@JsonIgnoreProperties(ignoreUnknown = true)
////@Data
////public class DeviceInfoDTO {
////    @JsonProperty("DeviceName")
////    @Schema(description = "设备名称")
////    private String deviceName;
////
////    @JsonProperty("Manufacturer")
////    @Schema(description = "制造商")
////    private String manufacturer;
////
////    @JsonProperty("DeviceType")
////    @Schema(description = "设备类型")
////    private String deviceType;
////
////    @JsonProperty("SerialNumber")
////    @Schema(description = "设备序列号")
////    private String serialNumber;
////
////    @JsonProperty("IpAddr")
////    @Schema(description = "设备 IP 地址")
////    private String ipAddr;
////
////    @JsonProperty("ChannelInfo")
////    @Schema(description = "通道信息列表")
////    private List<ChannelInfo> channelInfo;
////
////    @JsonProperty("DeviceVersion")
////    private DeviceVersion deviceVersion;
////
////    public static DeviceEntity convertToEntity(DeviceInfoDTO deviceInfo) {
////        DeviceEntity deviceEntity = new DeviceEntity();
////        deviceEntity.setDeviceName(deviceInfo.getDeviceName());
////        deviceEntity.setManufacturer(deviceInfo.getManufacturer());
////        deviceEntity.setDeviceType(deviceInfo.getDeviceType());
////        deviceEntity.setSerialNumber(deviceInfo.getSerialNumber());
////        deviceEntity.setIpAddr(deviceInfo.getIpAddr());
////        DeviceVersion deviceVersion= deviceInfo.getDeviceVersion();
////        if (deviceVersion != null) {
////            deviceEntity.setSoftware(deviceVersion.getSoftware());
////            deviceEntity.setUboot(deviceVersion.getUboot());
////            deviceEntity.setKernel(deviceVersion.getKernel());
////            deviceEntity.setHardware(deviceVersion.getHardware());
////        }
////        List<ChannelInfo> channelInfo1 = deviceInfo.getChannelInfo();
////        if (channelInfo1!= null && channelInfo1.size()>0) {
////            ChannelInfo channelInfo2 = channelInfo1.get(0);
////            deviceEntity.setDeviceId(channelInfo2.getDeviceId());
////            deviceEntity.setUuid(channelInfo2.getUuid());
////            deviceEntity.setChannelId(channelInfo2.getChannelId());
////        }
////        return deviceEntity;
////    }
////}
////@Data
////class DeviceVersion {
////    @JsonProperty("Software")
////    private String software;
////    @JsonProperty("Uboot")
////    private String uboot;
////    @JsonProperty("Kernel")
////    private String kernel;
////    @JsonProperty("Hardware")
////    private String hardware;
////}
////@Data
////class ChannelInfo {
////    @JsonProperty("ChannelId")
////    @Schema(description = "通道 ID")
////    private Integer channelId;
////    @JsonProperty("UUID")
////    @Schema(description = "通用唯一识别码")
////    private String uuid;
////    @JsonProperty("DeviceId")
////    @Schema(description = "设备 ID")
////    private String deviceId;
////}
////package com.unicom.video_server.dto;
////
////        import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
////        import com.fasterxml.jackson.annotation.JsonProperty;
////        import com.unicom.video_server.entity.DeviceEntity;
////        import io.swagger.v3.oas.annotations.media.Schema;
////        import lombok.Data;
////
////        import java.util.List;
////
////@JsonIgnoreProperties(ignoreUnknown = true)
////@Data
////public class DeviceInfoDTO {
////    @JsonProperty("DeviceName")
////    @Schema(description = "设备名称")
////    private String deviceName;
////
////    @JsonProperty("Manufacturer")
////    @Schema(description = "制造商")
////    private String manufacturer;
////
////    @JsonProperty("DeviceType")
////    @Schema(description = "设备类型")
////    private String deviceType;
////
////    @JsonProperty("SerialNumber")
////    @Schema(description = "设备序列号")
////    private String serialNumber;
////
////    @JsonProperty("IpAddr")
////    @Schema(description = "设备 IP 地址")
////    private String ipAddr;
////
////    @JsonProperty("ChannelInfo")
////    @Schema(description = "通道信息列表")
////    private List<ChannelInfo> channelInfo;
////
////    @JsonProperty("DeviceVersion")
////    private DeviceVersion deviceVersion;
////
////    public static DeviceEntity convertToEntity(DeviceInfoDTO deviceInfo) {
////        DeviceEntity deviceEntity = new DeviceEntity();
////        deviceEntity.setDeviceName(deviceInfo.getDeviceName());
////        deviceEntity.setManufacturer(deviceInfo.getManufacturer());
////        deviceEntity.setDeviceType(deviceInfo.getDeviceType());
////        deviceEntity.setSerialNumber(deviceInfo.getSerialNumber());
////        deviceEntity.setIpAddr(deviceInfo.getIpAddr());
////        DeviceVersion deviceVersion= deviceInfo.getDeviceVersion();
////        if (deviceVersion != null) {
////            deviceEntity.setSoftware(deviceVersion.getSoftware());
////            deviceEntity.setUboot(deviceVersion.getUboot());
////            deviceEntity.setKernel(deviceVersion.getKernel());
////            deviceEntity.setHardware(deviceVersion.getHardware());
////        }
////        List<ChannelInfo> channelInfo1 = deviceInfo.getChannelInfo();
////        if (channelInfo1!= null && channelInfo1.size()>0) {
////            ChannelInfo channelInfo2 = channelInfo1.get(0);
////            deviceEntity.setDeviceId(channelInfo2.getDeviceId());
////            deviceEntity.setUuid(channelInfo2.getUuid());
////            deviceEntity.setChannelId(channelInfo2.getChannelId());
////        }
////        return deviceEntity;
////    }
////}
////@Data
////class DeviceVersion {
////    @JsonProperty("Software")
////    private String software;
////    @JsonProperty("Uboot")
////    private String uboot;
////    @JsonProperty("Kernel")
////    private String kernel;
////    @JsonProperty("Hardware")
////    private String hardware;
////}
////@Data
////class ChannelInfo {
////    @JsonProperty("ChannelId")
////    @Schema(description = "通道 ID")
////    private Integer channelId;
////    @JsonProperty("UUID")
////    @Schema(description = "通用唯一识别码")
////    private String uuid;
////    @JsonProperty("DeviceId")
////    @Schema(description = "设备 ID")
////    private String deviceId;
////}//package com.unicom.video_server.dto;
////
////        import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
////        import com.fasterxml.jackson.annotation.JsonProperty;
////        import com.unicom.video_server.entity.DeviceEntity;
////        import io.swagger.v3.oas.annotations.media.Schema;
////        import lombok.Data;
////
////        import java.util.List;
////
////@JsonIgnoreProperties(ignoreUnknown = true)
////@Data
////public class DeviceInfoDTO {
////    @JsonProperty("DeviceName")
////    @Schema(description = "设备名称")
////    private String deviceName;
////
////    @JsonProperty("Manufacturer")
////    @Schema(description = "制造商")
////    private String manufacturer;
////
////    @JsonProperty("DeviceType")
////    @Schema(description = "设备类型")
////    private String deviceType;
////
////    @JsonProperty("SerialNumber")
////    @Schema(description = "设备序列号")
////    private String serialNumber;
////
////    @JsonProperty("IpAddr")
////    @Schema(description = "设备 IP 地址")
////    private String ipAddr;
////
////    @JsonProperty("ChannelInfo")
////    @Schema(description = "通道信息列表")
////    private List<ChannelInfo> channelInfo;
////
////    @JsonProperty("DeviceVersion")
////    private DeviceVersion deviceVersion;
////
////    public static DeviceEntity convertToEntity(DeviceInfoDTO deviceInfo) {
////        DeviceEntity deviceEntity = new DeviceEntity();
////        deviceEntity.setDeviceName(deviceInfo.getDeviceName());
////        deviceEntity.setManufacturer(deviceInfo.getManufacturer());
////        deviceEntity.setDeviceType(deviceInfo.getDeviceType());
////        deviceEntity.setSerialNumber(deviceInfo.getSerialNumber());
////        deviceEntity.setIpAddr(deviceInfo.getIpAddr());
////        DeviceVersion deviceVersion= deviceInfo.getDeviceVersion();
////        if (deviceVersion != null) {
////            deviceEntity.setSoftware(deviceVersion.getSoftware());
////            deviceEntity.setUboot(deviceVersion.getUboot());
////            deviceEntity.setKernel(deviceVersion.getKernel());
////            deviceEntity.setHardware(deviceVersion.getHardware());
////        }
////        List<ChannelInfo> channelInfo1 = deviceInfo.getChannelInfo();
////        if (channelInfo1!= null && channelInfo1.size()>0) {
////            ChannelInfo channelInfo2 = channelInfo1.get(0);
////            deviceEntity.setDeviceId(channelInfo2.getDeviceId());
////            deviceEntity.setUuid(channelInfo2.getUuid());
////            deviceEntity.setChannelId(channelInfo2.getChannelId());
////        }
////        return deviceEntity;
////    }
////}
////@Data
////class DeviceVersion {
////    @JsonProperty("Software")
////    private String software;
////    @JsonProperty("Uboot")
////    private String uboot;
////    @JsonProperty("Kernel")
////    private String kernel;
////    @JsonProperty("Hardware")
////    private String hardware;
////}
////@Data
////class ChannelInfo {
////    @JsonProperty("ChannelId")
////    @Schema(description = "通道 ID")
////    private Integer channelId;
////    @JsonProperty("UUID")
////    @Schema(description = "通用唯一识别码")
////    private String uuid;
////    @JsonProperty("DeviceId")
////    @Schema(description = "设备 ID")
////    private String deviceId;
////}
////package com.unicom.video_server.dto;
////
////        import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
////        import com.fasterxml.jackson.annotation.JsonProperty;
////        import com.unicom.video_server.entity.DeviceEntity;
////        import io.swagger.v3.oas.annotations.media.Schema;
////        import lombok.Data;
////
////        import java.util.List;
////
////@JsonIgnoreProperties(ignoreUnknown = true)
////@Data
////public class DeviceInfoDTO {
////    @JsonProperty("DeviceName")
////    @Schema(description = "设备名称")
////    private String deviceName;
////
////    @JsonProperty("Manufacturer")
////    @Schema(description = "制造商")
////    private String manufacturer;
////
////    @JsonProperty("DeviceType")
////    @Schema(description = "设备类型")
////    private String deviceType;
////
////    @JsonProperty("SerialNumber")
////    @Schema(description = "设备序列号")
////    private String serialNumber;
////
////    @JsonProperty("IpAddr")
////    @Schema(description = "设备 IP 地址")
////    private String ipAddr;
////
////    @JsonProperty("ChannelInfo")
////    @Schema(description = "通道信息列表")
////    private List<ChannelInfo> channelInfo;
////
////    @JsonProperty("DeviceVersion")
////    private DeviceVersion deviceVersion;
////
////    public static DeviceEntity convertToEntity(DeviceInfoDTO deviceInfo) {
////        DeviceEntity deviceEntity = new DeviceEntity();
////        deviceEntity.setDeviceName(deviceInfo.getDeviceName());
////        deviceEntity.setManufacturer(deviceInfo.getManufacturer());
////        deviceEntity.setDeviceType(deviceInfo.getDeviceType());
////        deviceEntity.setSerialNumber(deviceInfo.getSerialNumber());
////        deviceEntity.setIpAddr(deviceInfo.getIpAddr());
////        DeviceVersion deviceVersion= deviceInfo.getDeviceVersion();
////        if (deviceVersion != null) {
////            deviceEntity.setSoftware(deviceVersion.getSoftware());
////            deviceEntity.setUboot(deviceVersion.getUboot());
////            deviceEntity.setKernel(deviceVersion.getKernel());
////            deviceEntity.setHardware(deviceVersion.getHardware());
////        }
////        List<ChannelInfo> channelInfo1 = deviceInfo.getChannelInfo();
////        if (channelInfo1!= null && channelInfo1.size()>0) {
////            ChannelInfo channelInfo2 = channelInfo1.get(0);
////            deviceEntity.setDeviceId(channelInfo2.getDeviceId());
////            deviceEntity.setUuid(channelInfo2.getUuid());
////            deviceEntity.setChannelId(channelInfo2.getChannelId());
////        }
////        return deviceEntity;
////    }
////}
////@Data
////class DeviceVersion {
////    @JsonProperty("Software")
////    private String software;
////    @JsonProperty("Uboot")
////    private String uboot;
////    @JsonProperty("Kernel")
////    private String kernel;
////    @JsonProperty("Hardware")
////    private String hardware;
////}
////@Data
////class ChannelInfo {
////    @JsonProperty("ChannelId")
////    @Schema(description = "通道 ID")
////    private Integer channelId;
////    @JsonProperty("UUID")
////    @Schema(description = "通用唯一识别码")
////    private String uuid;
////    @JsonProperty("DeviceId")
////    @Schema(description = "设备 ID")
////    private String deviceId;
////}