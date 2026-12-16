package com.unicom.video_server.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 生成编码响应DTO
 * 用于接收第三方生成编码接口的响应
 *
 * @author caiguangzhou
 * @since 2026-01-15
 */
@Data
@ApiModel(value = "GenerateCodeResponseDTO", description = "生成编码响应DTO")
public class GenerateCodeResponseDTO {

    /**
     * 创建用户
     */
    @ApiModelProperty(value = "创建用户", example = "-1")
    private Integer createUser;

    /**
     * 创建时间
     */
    @ApiModelProperty(value = "创建时间", example = "2026-01-15 10:00:54")
    private String createTime;

    /**
     * 更新用户
     */
    @ApiModelProperty(value = "更新用户", example = "-1")
    private Integer updateUser;

    /**
     * 更新时间
     */
    @ApiModelProperty(value = "更新时间", example = "2026-01-15 10:00:54")
    private String updateTime;

    /**
     * 状态
     */
    @ApiModelProperty(value = "状态", example = "-1")
    private Integer status;

    /**
     * 是否删除
     */
    @ApiModelProperty(value = "是否删除", example = "-1")
    private Integer isDeleted;

    /**
     * ID
     */
    @ApiModelProperty(value = "ID", example = "643")
    private Long id;

    /**
     * 内部设备ID
     */
    @ApiModelProperty(value = "内部设备ID", example = "-1")
    private Long internalDeviceId;

    /**
     * 平台类型
     */
    @ApiModelProperty(value = "平台类型", example = "00")
    private String platformType;

    /**
     * 平台设备ID
     */
    @ApiModelProperty(value = "平台设备ID", example = "43012105941187000002")
    private String platformDeviceId;

    /**
     * 平台通道ID（需要设置到 DevicePushMapping 的 platformChannelId）
     */
    @ApiModelProperty(value = "平台通道ID", example = "43010303151187000014", required = true)
    private String platformChannelId;

    /**
     * 推送状态
     */
    @ApiModelProperty(value = "推送状态", example = "0")
    private Integer pushStatus;

    /**
     * 推送时间
     */
    @ApiModelProperty(value = "推送时间", example = "")
    private String pushTime;

    /**
     * 备注
     */
    @ApiModelProperty(value = "备注", example = "")
    private String remark;

    /**
     * 许可证号
     */
    @ApiModelProperty(value = "许可证号", example = "01234")
    private String licNo;

    /**
     * 数据来源
     */
    @ApiModelProperty(value = "数据来源", example = "1")
    private Integer dataSource;
}