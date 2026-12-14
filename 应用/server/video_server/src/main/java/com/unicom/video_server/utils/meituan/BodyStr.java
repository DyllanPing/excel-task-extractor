package com.unicom.video_server.utils.meituan;

import lombok.Data;

@Data
public class BodyStr {
    public String sociallyUniformNum;
    public String deviceCode;
    public String channelNo;
    public String deviceDesc;
    public String merchantId;
    public Integer syncMode;
}
