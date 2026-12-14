package com.unicom.video_server.service;

import com.unicom.video_server.dto.ReportAreaCompareQueryDTO;
import com.unicom.video_server.dto.ReportHolidayQueryDTO;
import com.unicom.video_server.dto.ReportOverviewQueryDTO;
import com.unicom.video_server.dto.ReportPeriodQueryDTO;
import com.unicom.video_server.dto.ReportStoreCompareQueryDTO;
import com.unicom.video_server.vo.ReportAreaCompareVO;
import com.unicom.video_server.vo.ReportHolidayVO;
import com.unicom.video_server.vo.ReportOverviewVO;
import com.unicom.video_server.vo.ReportPeriodVO;
import com.unicom.video_server.vo.ReportStoreCompareVO;

/**
 * 经营报表查询（V2.3.0 P3）。
 *
 * 数据来源：P1 门店客流日汇总、P2 门店告警日汇总、节假日配置表、现有 store/equipment_camera。
 */
public interface ReportQueryService {

    ReportOverviewVO getOverview(ReportOverviewQueryDTO dto);

    ReportPeriodVO getPeriod(ReportPeriodQueryDTO dto);

    ReportHolidayVO getHoliday(ReportHolidayQueryDTO dto);

    ReportStoreCompareVO getStoreCompare(ReportStoreCompareQueryDTO dto);

    ReportAreaCompareVO getAreaCompare(ReportAreaCompareQueryDTO dto);
}
