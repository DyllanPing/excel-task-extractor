package com.unicom.video_server.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;


/**
 * @author yangmao
 * @date 2025-01-10 04:39
 * @description CBSS区域信息
 */

@Data
@TableName("cbss_region")
public class CbssRegionPO {

	@Schema(description = "主键，自增")
	@TableId(type = IdType.AUTO)
	private String id;

	@Schema(description = "父节点")
	private String pid;

	@Schema(description = "层级")
	private Integer deep;

	@Schema(description = "区域名称")
	private String name;

	@Schema(description = "关联id")
	private Integer extId;

	@Schema(description = "排序")
	private Integer sort;

	@Schema(description = "创建时间")
    @JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd HH:mm:ss")
	private Date createTime;

	@Schema(description = "更新时间")
    @JsonFormat(timezone = "GMT+8",pattern = "yyyy-MM-dd HH:mm:ss")
	private Date updateTime;

	@Schema(description = "是否删除")
	private Integer deleteStatus;
}
