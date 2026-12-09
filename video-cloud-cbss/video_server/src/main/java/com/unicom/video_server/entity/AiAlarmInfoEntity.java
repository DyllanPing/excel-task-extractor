package com.unicom.video_server.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 智能预警信息表
 *
 * @TableName ai_alarm_info
 */
@TableName(value = "ai_alarm_info")
@Data
public class AiAlarmInfoEntity implements Serializable {
    /**
     * 主键，自增
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 用户id
     */
    @TableField(value = "user_id")
    private Long userId;

    /**
     * 设备id
     */
    @TableField(value = "equipment_id")
    private Long equipmentId;

    /**
     * 算法id
     */
    @TableField(value = "algorithm_id")
    private Integer algorithmId;


    /**
     * 图片名称
     */
    @TableField(value = "image_name")
    private String imageName;

    /**
     * 告警时间
     */
    @TableField(value = "alarm_time")
    private LocalDateTime alarmTime;

    /**
     * 创建时间
     */
    @TableField(value = "create_time")
    private LocalDateTime createTime;

    /**
     * 修改时间
     */
    @TableField(value = "update_time")
    private LocalDateTime updateTime;

    /**
     * 是否删除标志，0未删除
     */
    @TableField(value = "delete_status")
    private boolean deleteStatus;

    /**
     * 是否误报
     */
    @TableField(value = "is_misreport")
    private boolean misreport;

    /**
     * 二次确认是否误报
     */
    @TableField(value = "is_confirm_misreport")
    private boolean confirmMisreport;

    @TableField(value = "bucket_name")
    private String bucketName;

    // === AI 预警推送市监局相关字段（v1.8.1 延后子迭代），下个版本上线，暂关闭 ===
    // 注释原因：数据库未执行 SQL 添加新字段，使用 exist=false 让 MyBatis-Plus 不将这些字段
    //         加入 SELECT/INSERT/UPDATE SQL，避免 "Unknown column" 错误。
    //         下个版本执行 SQL 后，将 exist=false 改为 value="列名" 即可恢复。
    /**
     * 推送状态: 0-待推送, 1-推送中, 2-推送成功, 3-推送失败
     */
    @TableField(exist = false)
    private Integer pushStatus;

    /**
     * 市监局同步状态: 0-未同步, 1-已同步
     */
    @TableField(exist = false)
    private Integer syncStatus;

    /**
     * 推送方式: 0-未配置, 1-立刻推送, 2-人工多选
     */
    @TableField(exist = false)
    private Integer pushMethod;

    /**
     * 删除同步状态: 0-待同步, 1-同步中, 2-同步成功, 3-同步失败
     */
    @TableField(exist = false)
    private Integer deleteSyncStatus;

    /**
     * 告警内容描述
     */
    @TableField(exist = false)
    private String alarmContent;
    // ==================================================================

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}