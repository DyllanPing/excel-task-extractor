package com.unicom.video_server.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 云网小微订单受理记录。
 */
@Data
@TableName("cloud_network_ai_orders")
public class CloudNetworkAiOrderPO {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String orderId;

    private String aiOrderNo;

    private String mergerOrderId;

    private String status;

    private String customerName;

    private String contactPerson;

    private String contactPhone;

    private String contactPhoneEncrypt;

    private String city;

    private String district;

    private Date orderTime;

    private String packageName;

    private Integer quantity;

    private String accessNumber;

    private BigDecimal unitPrice;

    private BigDecimal totalAmount;

    private String developerCode;

    private String developerName;

    private String channelCode;

    private String channelName;

    private String contractNo;

    private Date createTime;

    private Date updateTime;
}
