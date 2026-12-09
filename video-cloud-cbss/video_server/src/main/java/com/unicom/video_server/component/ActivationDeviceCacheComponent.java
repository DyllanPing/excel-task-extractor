package com.unicom.video_server.component;

import com.alibaba.fastjson.JSON;
import com.unicom.utils.RedisComponent;
import com.unicom.video_server.entity.EquipmentCameraEntity;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/**
 * 设备激活信息短缓存，供高频接口 /openApi/getPassword 使用
 * <p>缓存key为请求中的 mac 或 deviceSN；设备变更、删除后需调用 {@link #evict(String)} 失效</p>
 */
@Slf4j
@Component
public class ActivationDeviceCacheComponent {

    /**
     * 设备激活信息缓存key前缀
     */
    private static final String CACHE_KEY_PREFIX = "activation_device:";

    /**
     * 设备激活信息缓存过期时间(秒)
     */
    private static final long CACHE_EXPIRE_SECONDS = 60L;

    @Resource
    private RedisComponent redisComponent;

    /**
     * 读取设备激活信息缓存
     *
     * @param identity 设备标识（mac 或 deviceSN）
     * @return 缓存设备，未命中或异常返回 null
     */
    public EquipmentCameraEntity read(String identity) {
        if (StringUtils.isBlank(identity)) {
            return null;
        }
        try {
            Object cached = redisComponent.get(CACHE_KEY_PREFIX + identity);
            return cached == null ? null : JSON.parseObject(cached.toString(), EquipmentCameraEntity.class);
        } catch (Exception e) {
            log.warn("读取设备激活信息缓存失败, identity={}", identity, e);
            return null;
        }
    }

    /**
     * 写入设备激活信息缓存
     *
     * @param identity 设备标识（mac 或 deviceSN）
     * @param camera   设备
     */
    public void write(String identity, EquipmentCameraEntity camera) {
        if (StringUtils.isBlank(identity) || camera == null) {
            return;
        }
        try {
            redisComponent.set(CACHE_KEY_PREFIX + identity, JSON.toJSONString(camera), CACHE_EXPIRE_SECONDS);
        } catch (Exception e) {
            log.warn("写入设备激活信息缓存失败, identity={}", identity, e);
        }
    }

    /**
     * 清除设备激活信息缓存（设备变更、删除后调用）
     *
     * @param identity 设备标识（mac 或 deviceSN）
     */
    public void evict(String identity) {
        if (StringUtils.isBlank(identity)) {
            return;
        }
        try {
            redisComponent.del(CACHE_KEY_PREFIX + identity);
        } catch (Exception e) {
            log.warn("清除设备激活信息缓存失败, identity={}", identity, e);
        }
    }
}
