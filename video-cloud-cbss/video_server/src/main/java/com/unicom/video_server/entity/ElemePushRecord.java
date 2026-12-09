package com.unicom.video_server.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.util.Date;

@Data
@TableName(value = "mclz_eleme_push_record")
@ApiModel(value = "ElemePushRecord", description = "淘宝(饿了么)推送记录表")
public class ElemePushRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键ID")
    @TableId(type = IdType.AUTO)
    private Long id;

    @ApiModelProperty("内部设备ID，关联equipment_camera.id")
    private Long equipmentId;

    @ApiModelProperty("资源包ID，关联resource_package.id")
    private Long resourceId;

    @ApiModelProperty("许可证号")
    private String licenseNo;

    @ApiModelProperty("门店ID")
    private String shopId;

    @ApiModelProperty("供应商ID")
    private String supplyId;

    @ApiModelProperty("设备SN")
    private String deviceSn;

    @ApiModelProperty("设备名称")
    private String deviceName;

    @ApiModelProperty("设备子类型")
    private Integer subType;

    @ApiModelProperty("操作类型: 1-新增, 2-修改, 3-删除")
    private String operateType;

    @ApiModelProperty("推送状态: 0-未推送, 1-已推送, 2-推送失败")
    private Integer pushStatus;

    @ApiModelProperty("推送时间")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date pushTime;

    @ApiModelProperty("淘宝响应结果")
    private String responseResult;

    @ApiModelProperty("逻辑删除: 0-未删除, 1-已删除")
    private Integer deleteStatus;

    @ApiModelProperty("删除方式: 0-正常删除, 1-过期删除")
    private Integer deleteMethod;

    @ApiModelProperty("创建时间")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;

    @ApiModelProperty("更新时间")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;

    @ApiModelProperty("备注")
    private String remark;
}
