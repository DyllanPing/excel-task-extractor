package com.unicom.video_server.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.Date;

@Data
// @EqualsAndHashCode(callSuper = true)
@TableName(value = "mclz_device_push_task_trace")
@ApiModel(value = "DevicePushTaskTrace", description = "设备推送任务追踪表")
public class DevicePushTaskTrace implements Serializable {
	private static final long serialVersionUID = 1L;

	@ApiModelProperty("主键ID")
	@TableId(type = IdType.AUTO)
	private Long id;

	@ApiModelProperty("任务唯一标识")
	private String taskTraceId;

	@ApiModelProperty("许可证号")
	private String licNo;

	@ApiModelProperty("社会信用代码")
	private String unisCid;

	/**
	 * 设备表的主键
	 */
	@ApiModelProperty("设备id")
	private Long EquipmentCameraId;

	@ApiModelProperty("任务状态: 0-待处理, 1-处理中, 2-成功, 3-失败")
	private Integer taskStatus;

	@ApiModelProperty("当前执行步骤")
	private String currentStep;

	@ApiModelProperty("步骤详情")
	private String stepDetail;

	@ApiModelProperty("错误信息")
	private String errorMessage;

	@ApiModelProperty("任务开始时间")
	private Date startTime;

	@ApiModelProperty("任务结束时间")
	private Date endTime;

	@ApiModelProperty("任务更新时间")
	private Date updateTime;

	@ApiModelProperty("执行时长(毫秒)")
	private Long duration;

	@ApiModelProperty("企业联系人")
	private String enterprisePerson;
	/**
	 * 企业名称
	 */
	@ApiModelProperty("企业名称")
	private String enterpriseName;
	//用于回显的字段
	@ApiModelProperty(value = "关键监控环节名称", example = "01", required = true)
	private String monitorId;
	//这个是之前传id的字段
	@ApiModelProperty(value = "关键监控环节id", example = "厨房", required = true)
	private String monitorName;
}
