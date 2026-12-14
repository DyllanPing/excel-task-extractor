package com.unicom.video_server.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class PageDeviceExportVO {
    @ExcelProperty("设备编号")
    private String deviceId;

    @ExcelProperty("通道编号")
    private String channelId;

    @ExcelProperty("MAC地址")
    private String macAddress;

    @ExcelProperty("宽带号")
    private String serialNumber;

    @ExcelProperty("设备名称")
    private String name;

    @ExcelProperty("用户账号")
    private String username;

    @ExcelProperty("企业名称")
    private String enterpriseName;

    @ExcelProperty("运行状态")
    private String onlineStatus;

    @ExcelProperty("创建时间")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private String createTime;

    @ExcelProperty("资源包信息")
    private String resource;

    @ExcelProperty("区域")
    private String regionName;

    @ExcelProperty("是否能推送")
    private String pushMclzStatus;

    @ExcelProperty("推送市监局状态")
    private String pushStatusDesc;

    @ExcelProperty("推送美团状态")
    private String meiTuanStatus;
    @ExcelProperty("推送淘宝状态")
    private String taoBaoStatus;

    @ExcelProperty("生产/经营许可证号（市监）")
    private String licNo;

    @ExcelProperty("统一社会信用代码（美团）")
    private String creditCode;

    @ExcelProperty("统一社会信用代码（淘宝）")
    private String taobaoCreditCode;

    public static PageDeviceExportVO convertToExportVO(PageDeviceVO vo, String onlineStatus, String regionName, String pushMclzStatus, String pushStatusDesc, String taoBaoStatus, String meiTuanStatus) {
        PageDeviceExportVO exportVO = new PageDeviceExportVO();
        exportVO.setDeviceId(vo.getDeviceId());
        exportVO.setChannelId(vo.getChannelId());
        exportVO.setMacAddress(vo.getMacAddress());
        exportVO.setSerialNumber(vo.getSerialNumber());
        exportVO.setName(vo.getName());
        exportVO.setUsername(vo.getUsername());
        exportVO.setEnterpriseName(vo.getEnterpriseName());
        exportVO.setOnlineStatus(onlineStatus);
        exportVO.setCreateTime(vo.getCreateTime());
        exportVO.setResource(vo.getResource());
        exportVO.setRegionName(regionName);
        exportVO.setPushMclzStatus(pushMclzStatus);
        exportVO.setPushStatusDesc(pushStatusDesc);
        exportVO.setTaoBaoStatus(taoBaoStatus);
        exportVO.setMeiTuanStatus(meiTuanStatus);
        exportVO.setLicNo(vo.getMclzPushStatus() != null && vo.getMclzPushStatus() == 1 ? vo.getLicNo() : null);
        exportVO.setCreditCode(vo.getMeituanPushStatus() != null && vo.getMeituanPushStatus() == 1 ? vo.getCreditCode() : null);
        exportVO.setTaobaoCreditCode(vo.getTaobaoPushStatus() != null && vo.getTaobaoPushStatus() == 1 ? vo.getTaobaoCreditCode() : null);
        return exportVO;
    }
}
