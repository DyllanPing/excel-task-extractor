package com.unicom.video_server.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.unicom.video_server.entity.ReportHolidayConfigEntity;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

public interface ReportHolidayService extends IService<ReportHolidayConfigEntity> {

    /**
     * 指定年份的节假日区间配置，按开始日期升序。
     */
    List<ReportHolidayConfigEntity> listByYear(int year);

    /**
     * 指定年份的节假日日期集合（含区间内每一天，不含调休补班日）。
     */
    Set<LocalDate> holidayDates(int year);

    /**
     * 是否为节假日（含周末？否，仅配置的法定节假日）。
     */
    boolean isHoliday(LocalDate date);
}
