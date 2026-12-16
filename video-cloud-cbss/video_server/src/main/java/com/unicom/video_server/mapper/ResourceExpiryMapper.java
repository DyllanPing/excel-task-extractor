package com.unicom.video_server.mapper;

import com.unicom.video_server.entity.ResourceExpiryBindingEntity;
import com.unicom.video_server.entity.AiAlgorithmEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface ResourceExpiryMapper {
    boolean isExpired(@Param("resourceId") Long resourceId, @Param("today") LocalDateTime today);

    List<ResourceExpiryBindingEntity> listCandidates(@Param("afterId") long afterId, @Param("today") LocalDateTime today,
                                               @Param("now") LocalDateTime now, @Param("retryOnly") boolean retryOnly);

    int countInvalidDates();

    ResourceExpiryBindingEntity lockBinding(@Param("id") Long id);

    int releaseBinding(@Param("id") Long id);

    int releaseQuota(@Param("resourceId") Long resourceId);

    boolean hasAlgorithmSupport(@Param("equipmentId") Long equipmentId, @Param("algorithmId") Long algorithmId,
                                @Param("now") LocalDateTime now, @Param("today") LocalDateTime today);

    boolean hasPushSupport(@Param("equipmentId") Long equipmentId, @Param("pushType") Integer pushType,
                           @Param("now") LocalDateTime now, @Param("today") LocalDateTime today);

    Integer getNewerPushSyncStatus(@Param("binding") ResourceExpiryBindingEntity binding);

    List<AiAlgorithmEntity> listExpiredAlgorithms(@Param("resourceTypeId") Integer resourceTypeId);

    int complete(@Param("id") Long id);

    int fail(@Param("id") Long id, @Param("retryTime") LocalDateTime retryTime, @Param("error") String error);
}
