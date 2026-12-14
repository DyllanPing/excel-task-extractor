package com.unicom.video_server.dto;


import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 明厨视频中台-通道信息返回实体类
 */
@Data
@ApiModel(description = "通道信息")
public class DeviceChannelOld {


    /**
     * 数据库自增ID
     */
    @ApiModelProperty("数据库自增ID")
    private int id;

    /**
     * 通道国标编号
     */
    @ApiModelProperty("通道国标编号")
    private String channelId;

    /**
     * 设备国标编号
     */
    @ApiModelProperty("设备国标编号")
    private String deviceId;

    /**
     * 通道名
     */
    @ApiModelProperty("名称")
    private String name;

    /**
     * 生产厂商
     */
    @ApiModelProperty("生产厂商")
    private String manufacture;

    /**
     * 型号
     */
    @ApiModelProperty("型号")
    private String model;

    /**
     * 设备归属
     */
    @ApiModelProperty("设备归属")
    private String owner;

    /**
     * 行政区域
     */
    @ApiModelProperty("行政区域")
    private String civilCode;

    /**
     * 警区
     */
    @ApiModelProperty("警区")
    private String block;

    /**
     * 安装地址
     */
    @ApiModelProperty("安装地址")
    private String address;

    /**
     * 是否有子设备 1有, 0没有
     */
    @ApiModelProperty("是否有子设备 1有, 0没有")
    private int parental;

    /**
     * 父级id
     */
    @ApiModelProperty("父级id")
    private String parentId;

    /**
     * 信令安全模式  缺省为0; 0:不采用; 2: S/MIME签名方式; 3: S/ MIME加密签名同时采用方式; 4:数字摘要方式
     */
    @ApiModelProperty("信令安全模式  缺省为0; 0:不采用; 2: S/MIME签名方式; 3: S/ MIME加密签名同时采用方式; 4:数字摘要方式")
    private int safetyWay;

    /**
     * 注册方式 缺省为1;1:符合IETFRFC3261标准的认证注册模 式; 2:基于口令的双向认证注册模式; 3:基于数字证书的双向认证注册模式
     */
    @ApiModelProperty("注册方式 缺省为1;1:符合IETFRFC3261标准的认证注册模 式; 2:基于口令的双向认证注册模式; 3:基于数字证书的双向认证注册模式")
    private int registerWay;

    /**
     * 证书序列号
     */
    @ApiModelProperty("证书序列号")
    private String certNum;

    /**
     * 证书有效标识 缺省为0;证书有效标识:0:无效1: 有效
     */
    @ApiModelProperty("证书有效标识 缺省为0;证书有效标识:0:无效1: 有效")
    private int certifiable;

    /**
     * 证书无效原因码
     */
    @ApiModelProperty("证书无效原因码")
    private int errCode;

    /**
     * 证书终止有效期
     */
    @ApiModelProperty("证书终止有效期")
    private String endTime;

    /**
     * 保密属性 缺省为0; 0:不涉密, 1:涉密
     */
    @ApiModelProperty("保密属性 缺省为0; 0:不涉密, 1:涉密")
    private String secrecy;

    /**
     * IP地址
     */
    @ApiModelProperty("IP地址")
    private String ipAddress;

    /**
     * 端口号
     */
    @ApiModelProperty("端口号")
    private int port;

    /**
     * 密码
     */
    @ApiModelProperty("密码")
    private String password;

    /**
     * 云台类型
     */
    @ApiModelProperty("云台类型")
    @JsonProperty("PTZType")
    private int ptztype;

    /**
     * 云台类型描述字符串
     */
    @ApiModelProperty("云台类型描述字符串")
    @JsonProperty("PTZTypeText")
    private String ptztypeText;

    /**
     * 创建时间
     */
    @ApiModelProperty("创建时间")
    private String createTime;

    /**
     * 更新时间
     */
    @ApiModelProperty("更新时间")
    private String updateTime;

    /**
     * 在线/离线
     * 1在线,0离线
     * 默认在线
     * 信令:
     * <Status>ON</Status>
     * <Status>OFF</Status>
     * 遇到过NVR下的IPC下发信令可以推流， 但是 Status 响应 OFF
     */
    @ApiModelProperty("在线/离线， 1在线,0离线")
    private Integer status;

    /**
     * 经度
     */
    @ApiModelProperty("经度")
    private double longitude;

    /**
     * 纬度
     */
    @ApiModelProperty("纬度")
    private double latitude;

    /**
     * 经度 GCJ02
     */
    @ApiModelProperty("GCJ02坐标系经度")
    private double longitudeGcj02;

    /**
     * 纬度 GCJ02
     */
    @ApiModelProperty("GCJ02坐标系纬度")
    private double latitudeGcj02;

    /**
     * 经度 WGS84
     */
    @ApiModelProperty("WGS84坐标系经度")
    private double longitudeWgs84;

    /**
     * 纬度 WGS84
     */
    @ApiModelProperty("WGS84坐标系纬度")
    private double latitudeWgs84;

    /**
     * 子设备数
     */
    @ApiModelProperty("子设备数")
    private int subCount;

    /**
     * 流唯一编号，存在表示正在直播
     */
    @ApiModelProperty("流唯一编号，存在表示正在直播")
    private String streamId;

    /**
     * 是否含有音频
     */
    @ApiModelProperty("是否含有音频")
    private boolean hasAudio;

    /**
     * 标记通道的类型，0->国标通道 1->直播流通道 2->业务分组/虚拟组织/行政区划
     */
    @ApiModelProperty("标记通道的类型，0->国标通道 1->直播流通道 2->业务分组/虚拟组织/行政区划")
    private int channelType;

    /**
     * 业务分组
     */
    @ApiModelProperty("业务分组")
    private String businessGroupId;

    /**
     * GPS的更新时间
     */
    @ApiModelProperty("GPS的更新时间")
    private String gpsTime;

    @ApiModelProperty("资源包ID")
    private String packageId;


    @ApiModelProperty("是否开启云录像")
    private Integer isCloudRecord;

    @ApiModelProperty("云录像保存天数")
    private Integer cloudRecordSaveDays;

    @ApiModelProperty("视频编码")
    private String vcodec;

    @ApiModelProperty("清晰度")
    private String clarity;

    @ApiModelProperty("生产经营许可证号")
    private String licNo;

}
