package com.unicom.video_server.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.unicom.video_server.entity.ReportHolidayConfigEntity;
import com.unicom.video_server.mapper.ReportHolidayConfigMapper;
import com.unicom.video_server.service.ReportHolidayService;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class ReportHolidayServiceImpl
        extends ServiceImpl<ReportHolidayConfigMapper, ReportHolidayConfigEntity>
        implements ReportHolidayService {

    @Override
    public List<ReportHolidayConfigEntity> listByYear(int year) {
        return baseMapper.selectList(new LambdaQueryWrapper<ReportHolidayConfigEntity>()
                .eq(ReportHolidayConfigEntity::getHolidayYear, year)
                .orderByAsc(ReportHolidayConfigEntity::getStartDate));
    }

    @Override
    public Set<LocalDate> holidayDates(int year) {
        List<ReportHolidayConfigEntity> configs = listByYear(year);
        Set<LocalDate> dates = new HashSet<>();
        for (ReportHolidayConfigEntity config : configs) {
            if (Integer.valueOf(1).equals(config.getIsAdjustWorkday())) {
                continue;
            }
            if (config.getStartDate() == null || config.getEndDate() == null) {
                continue;
            }
            LocalDate date = config.getStartDate();
            while (!date.isAfter(config.getEndDate())) {
                dates.add(date);
                date = date.plusDays(1);
            }
        }
        return dates;
    }

    @Override
    public boolean isHoliday(LocalDate date) {
        if (date == null) {
            return false;
        }
        List<ReportHolidayConfigEntity> configs = listByYear(date.getYear());
        if (configs.isEmpty()) {
            return false;
        }
        for (ReportHolidayConfigEntity config : configs) {
            if (Integer.valueOf(1).equals(config.getIsAdjustWorkday())) {
                continue;
            }
            if (!date.isBefore(config.getStartDate()) && !date.isAfter(config.getEndDate())) {
                return true;
            }
        }
        return false;
    }
}
