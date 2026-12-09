package com.unicom.video_server.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@TableName("ai_alarm_daily_stat")
public class AiAlarmDailyStatEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;
    private Date statDate;
    private String regionId;
    private Long equipmentId;
    private String equipmentName;
    private Integer algorithmId;
    private String algorithmName;
    private Integer alarmCount;
    private Integer misreportCount;
    private Date createTime;
    private Date updateTime;
}
