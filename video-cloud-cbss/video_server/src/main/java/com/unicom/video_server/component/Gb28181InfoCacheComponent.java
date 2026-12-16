package com.unicom.video_server.component;

import com.alibaba.fastjson.JSON;
import com.unicom.utils.RedisComponent;
import com.unicom.video_server.vo.GB28181VO;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/**
 * 设备国标信息结果缓存，供高频接口 /openApi/getGB28181 使用
 * <p>缓存key为请求中的 mac 或 deviceSN；设备、音视频配置变更后需调用 {@link #evict(String)} 失效</p>
 */
@Slf4j
@Component
public class Gb28181InfoCacheComponent {

    /**
     * 国标信息缓存key前缀
     */
    private static final String CACHE_KEY_PREFIX = "gb28181_info:";

    /**
     * 国标信息缓存过期时间(秒)
     */
    private static final long CACHE_EXPIRE_SECONDS = 300L;

    @Resource
    private RedisComponent redisComponent;

    /**
     * 读取国标信息缓存
     *
     * @param identity 设备标识（mac 或 deviceSN）
     * @return 缓存结果，未命中或异常返回 null
     */
    public GB28181VO read(String identity) {
        if (StringUtils.isBlank(identity)) {
            return null;
        }
        try {
            Object cached = redisComponent.get(CACHE_KEY_PREFIX + identity);
            return cached == null ? null : JSON.parseObject(cached.toString(), GB28181VO.class);
        } catch (Exception e) {
            log.warn("读取国标信息缓存失败, identity={}", identity, e);
            return null;
        }
    }

    /**
     * 写入国标信息缓存
     *
     * @param identity 设备标识（mac 或 deviceSN）
     * @param gb       国标信息
     */
    public void write(String identity, GB28181VO gb) {
        if (StringUtils.isBlank(identity) || gb == null) {
            return;
        }
        try {
            redisComponent.set(CACHE_KEY_PREFIX + identity, JSON.toJSONString(gb), CACHE_EXPIRE_SECONDS);
        } catch (Exception e) {
            log.warn("写入国标信息缓存失败, identity={}", identity, e);
        }
    }

    /**
     * 清除国标信息缓存（设备或音视频配置变更后调用）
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
            log.warn("清除国标信息缓存失败, identity={}", identity, e);
        }
    }
}
