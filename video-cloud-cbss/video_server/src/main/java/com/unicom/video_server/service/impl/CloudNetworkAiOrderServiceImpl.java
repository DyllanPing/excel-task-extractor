package com.unicom.video_server.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.unicom.video_server.mapper.CloudNetworkAiOrderMapper;
import com.unicom.video_server.po.CloudNetworkAiOrderPO;
import com.unicom.video_server.service.CloudNetworkAiOrderService;
import org.springframework.stereotype.Service;

@Service
public class CloudNetworkAiOrderServiceImpl
        extends ServiceImpl<CloudNetworkAiOrderMapper, CloudNetworkAiOrderPO>
        implements CloudNetworkAiOrderService {
}
