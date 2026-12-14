package com.unicom.video_server.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.util.Date;

/**
 * fileName: DevicePushMapping.java
 * @author caiguangzhou
 *     date: 2025年11月13日
 * description: 设备推送映射实体类，用于内部设备与外部平台设备标识符的映射
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@TableName(value = "mclz_device_push_mapping")
@ApiModel(value = "DevicePushMapping", description = "设备推送映射表，用于内部设备与外部平台设备标识符的映射")
public class DevicePushMapping extends BaseEntity implements Serializable {

	private static final long serialVersionUID = -1657019456751378772L;

    /**
     * 主键ID
     */
    @ApiModelProperty("主键ID")
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 内部设备ID，关联mclz_device表的id字段
     */
    @ApiModelProperty("内部设备ID，关联mclz_device表的id字段")
    private Long internalDeviceId;

    /**
     * 平台类型, 0:省市场监督管理局
     */
    @ApiModelProperty("平台类型, 0:省市场监督管理局")
    private String platformType;

    /**
     * 外部平台的设备标识符
     */
    @ApiModelProperty("外部平台的设备标识符")
    private String platformDeviceId;

    /**
     * 外部平台的通道标识符（解决与内部channelId不一致的问题）
	 * <p>由于生成编码时要求唯一,故推送/删除省市场监管局的数据时,使用通道id作为id调用接口</p>
     */
    @ApiModelProperty("外部平台的通道标识符（解决与内部channelId不一致的问题）")
    private String platformChannelId;

    /**
     * 推送状态
     */
    @ApiModelProperty("推送状态")
    private Integer pushStatus;

    /**
     * 推送时间
     */
    @ApiModelProperty("推送时间")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date pushTime;

    /**
     * 备注
     */
    @ApiModelProperty("备注")
    private String remark;

    /**
     * 许可证号，用于推送时关联的许可信息
     */
    @ApiModelProperty("许可证号，用于推送时关联的许可信息")
    private String licNo;

    /**
     * 许可证号，用于推送时关联的许可信息
     */
    @ApiModelProperty("是否获取过明厨映射编号")
    private Boolean Customize;
}
