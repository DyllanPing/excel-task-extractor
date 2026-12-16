package com.unicom.video_server.dto;

import io.swagger.annotations.ApiModel;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@ApiModel("主体许可信息")
public class LicenseItem {
	/**
	 * 许可证编号
	 */
	String licNo;

	/**
	 * 社会信用代码（个体生产者为身份证号码）
	 */
	String unisCID;

	/**
	 * 生产经营者名称
	 */
	String operName;

	/**
	 * 生产地址
	 */
	String opLoc;

	/**
	 * 主体业态
	 * <p>1食品销售者；2餐饮服务经营者；3集中用餐单位食堂；4仅销售预包装食品经营者；5普通食品生产；6特殊食品生产；</p>
	 */
	String mainBiss;

//	/**
//	 * 主体业态明细
//	 * <b>5位编码</b>
//	 * {@link IDictService#getMonitoringTree}
//	 * <b>推送设备数据时,会校验主体业态与设备的监控环节对应关系</b>
//	 * <p>02002,02003 >> 60 >> 特殊食品销售</p>
//	 * <p>02001,02003 >> 50 >> 普通食品销售</p>
//	 */
	String entCategoryAlllevel;

//	/**
//	 * 主体业态
//	 * <b>2位编码</b>
//	 * {@link IDictService#getMonitoringTree}
//	 * <p>01,03              >> 01-07       普通食品生产、湘小作坊</p>
//	 * <p>09                 >> 20-35       特殊食品生产</p>
//	 * <p>06,10,04           >> 70-77       餐饮服务、单位食堂、湘小餐饮</p>
//	 * <p>05,07,08,11        >> 50          其他食品经营者、预包装、食用农产品集中交易市场、湘小食品店</p>
//	 * <p>02 并且 业态明细是 02001,02003  >> 50      普通食品流通</p>
//	 * <p>02 并且 业态明细是 02002,02003  >> 60      特殊食品流通</p>
//	 */
	String entClassify;
}
