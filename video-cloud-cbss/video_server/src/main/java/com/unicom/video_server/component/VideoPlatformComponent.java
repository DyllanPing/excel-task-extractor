package com.unicom.video_server.component;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.unicom.video_server.dto.AiConfigureDeviceDTO;
import com.unicom.video_server.dto.DeviceIdDto;
import com.unicom.video_server.dto.EquipmentPushPO;
import com.unicom.video_server.dto.OssRecordInfo;
import com.unicom.video_server.entity.EquipmentCameraEntity;
import com.unicom.video_server.entity.OssServersEntity;
import com.unicom.video_server.mapper.EquipmentCameraMapper;
import com.unicom.video_server.mapper.OssServersMapper;
import com.unicom.video_server.utils.UnzippingInterceptorUtil;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

@Slf4j
@Component
public class VideoPlatformComponent {
    public static final MediaType JSONMediaType = MediaType.parse("application/json; charset=utf-8");
    @Value("${videoPlatform.accessId}")
    private String accessId;
    @Value("${videoPlatform.accessSecret}")
    private String accessSecret;
    @Value("${videoPlatform.url}")
    private String videoPlatformUrl;

    @Value("${gbCascade.mclz.catalogId}")
    String mclzCatalogId;
    @Resource
    private OssServersMapper ossServersMapper;
    @Resource
    private EquipmentCameraMapper equipmentCameraMapper;


    public static OkHttpClient getClient() {
        return LazyHolder.client;
    }

    /**
     * 添加国标级联 URL
     * <p>isRegister=0 </p>
     */
    private static final String UPDATE_CHANNEL_FOR_GB = "/api/platform/update_channel_for_gb?isRegister=0";

    /**
     * 调取中台级联设备删除
     */
    private static final String CANCEL_EQUIPMENT_PUSH_URLS = "/api/platform/del_channel_for_gb";
    private static final String CHANNEL_LIST_GB = "/api/platform/channel_list";
    /**
     * 分页查询通道URL
     */
    private String channelURLs = "/api/device/query/devices/";


    /**
     * 同步设备通道URL
     */
    private String syncURLs = "/api/device/query/devices/";

    /**
     * 同步设备通道状态URL
     */
    private String syncStatusURLs = "/api/device/query/";


    //获取快照
    public Response getQuickSnap(String deviceId, String channelId) throws IOException {
        String quickSnapURLs = "/api/device/query/snap";
        Request request = publicGetRequest(getPubUrl() + quickSnapURLs + "/" + deviceId + "/" + channelId);
        return getClient().newCall(request).execute();
    }

    /**
     * 远程重启
     */
    public Response getTeleboot(String deviceId) throws Exception {
        String getTelebootUrl = "/api/device/control/teleboot/";
        String url = getPubUrl() + getTelebootUrl + deviceId;
        Request request = publicGetRequest(url);
        return getClient().newCall(request).execute();
    }

    private String getPubUrl() {
        return videoPlatformUrl.split(",")[0];
    }

    private String getPubUrl(Integer index) {
        return videoPlatformUrl.split(",")[index];
    }

    private Request publicGetRequest(String url) {
        return publicGetRequest(url, 0);
    }
    
    private Request publicGetRequest(String url, Integer index) {
        Request request;
        request = new Request.Builder().url(url)
                .addHeader("accessKey", accessId.split(",")[index])
                .addHeader("secretKey", accessSecret.split(",")[index])
                .get()
                .build();
        return request;
    }
    private Request publicDeleteRequest(String url, RequestBody requestBody) {
        return publicDeleteRequest(url, requestBody, 0);
    }
    
    private Request publicDeleteRequest(String url, RequestBody requestBody, Integer index) {
        Request request;
        request = new Request.Builder().url(url)
                .addHeader("accessKey", accessId.split(",")[index])
                .addHeader("secretKey", accessSecret.split(",")[index])
                .delete(requestBody)
                .build();
        return request;
    }

    private Request publicPostRequest(String url, RequestBody requestBody) {
        Request request;
        request = new Request.Builder().url(url)
                .addHeader("accessKey", accessId.split(",")[0])
                .addHeader("secretKey", accessSecret.split(",")[0])
                .post(requestBody)
                .build();
        return request;
    }

    /**
     * 点播
     *
     * @param deviceId,
     * @param channelId
     * @return
     */
    public Response play(String deviceId, String channelId) throws IOException {
        /**
         * 点播
         */
        String playUrl = "/api/play/start";
        String thisUrl = getPubUrl() + playUrl + "/" + deviceId + "/" + channelId;
        Request request = publicGetRequest(thisUrl);
        return getClient().newCall(request).execute();
    }


    /**
     * 断流接口
     *
     * @param deviceId  设备ID
     * @param channelId 通道ID
     * @return Response
     */
    public Response stopPlay(String deviceId, String channelId) throws IOException {
        /**
         * 点播
         */
        String playUrl = "/api/play/stop";
        String thisUrl = getPubUrl() + playUrl + "/" + deviceId + "/" + channelId;
        Request request = publicGetRequest(thisUrl);
        return getClient().newCall(request).execute();
    }

    /**
     * 获取监控点回放取流URL
     *
     * @param deviceId,
     * @param channelId
     * @return
     */
    public Response playback(String deviceId, String channelId, String startTime, String endTime) throws IOException {
        log.info("----------Start----------------");
        /**
         * 回放拖动播放
         */
        String playbackUrl = "/api/playback/start";
        Request request = publicGetRequest(getPubUrl() + playbackUrl + "/" + deviceId + "/" + channelId + "?startTime=" + startTime + "&endTime=" + endTime);
        return getClient().newCall(request).execute();
    }

    /**
     * 回放拖动播放
     *
     * @param streamId,
     * @param seekTime
     */
    public Response playSeek(String streamId, long seekTime) throws IOException {
        /**
         * 获取监控点回放取流URL
         */
        String playSeekUrl = "/api/playback/seek";
        Request request = publicGetRequest(getPubUrl() + playSeekUrl + "/" + streamId + "/" + seekTime);
        return getClient().newCall(request).execute();
    }

    /**
     * 分页查询通道
     *
     * @param deviceId,
     * @return
     */
    public Response getChannelList(String deviceId, int page, int count) throws IOException {
        /**
         * 分页查询通道URL
         */
        String queryDeviceUrl = "/api/device/query/devices";
        String url = getPubUrl() + queryDeviceUrl + "/" + deviceId + "/" + "channels" + "?page=" + page + "&count=" + count;
        Request request = publicGetRequest(url);
        return getClient().newCall(request).execute();
    }

    public Response getDeviceStatus() throws IOException {
        RequestBody emptyBody = RequestBody.create(JSONMediaType,new byte[0]);
        Request request = publicPostRequest(getPubUrl() + "/api/device/query/queryOnline",emptyBody);
        return getClient().newCall(request).execute();
    }

    /**
     * 云台控制
     *
     * @param deviceId,
     * @param channelId,
     * @param command,       实现四个角度移动，上下左右：up,down,left,right
     * @param horizonSpeed,
     * @param verticalSpeed,
     * @param zoomSpeed
     * @return
     */
    public Response control(String deviceId, String channelId, String command, int horizonSpeed, int verticalSpeed, int zoomSpeed) throws IOException {
        /**
         * 云台控制URL
         */
        String controlUrl = "/api/ptz/control";
        String thisUrl = getPubUrl() + controlUrl + "/" + deviceId + "/" + channelId +
                "?command=" + command + "&horizonSpeed=" + horizonSpeed + "&verticalSpeed=" + verticalSpeed + "&zoomSpeed=" + zoomSpeed;
        RequestBody requestBody = new FormBody.Builder().build();
        Request request = publicPostRequest(thisUrl, requestBody);
        return getClient().newCall(request).execute();
    }

    /**
     * 获取相应中台的视频接入的配置信息
     *
     * @return response
     * @throws IOException
     */
    public Response getSipConfigInfo(Integer platformId) throws IOException {
        /**
         * 获取中台配置信息URL
         */
        String getSipUrl = "/api/server/system/configInfo";
        String thisUrl = videoPlatformUrl.split(",")[platformId] + getSipUrl;
        Request request = new Request.Builder().url(thisUrl)
                .addHeader("accessKey", accessId.split(",")[platformId])
                .addHeader("secretKey", accessSecret.split(",")[platformId])
                .get()
                .build();

        return getClient().newCall(request).execute();
    }

    public Response setAiConfigByCode(AiConfigureDeviceDTO aiConfigureDeviceDTO) throws IOException {
        RequestBody requestBody = RequestBody.create(JSONMediaType, JSON.toJSONString(aiConfigureDeviceDTO));
        log.info("传给中台的参数：" + JSON.toJSONString(aiConfigureDeviceDTO));
        Request request = publicPostRequest(getPubUrl() + "/api/operation/setAiConfigByCode", requestBody);
        return getClient().newCall(request).execute();
    }


    public Response removeAiConfigByCodes(AiConfigureDeviceDTO aiConfigureDeviceDTO) throws IOException {
        if (aiConfigureDeviceDTO == null ||
                aiConfigureDeviceDTO.getAlgorithmCodes() == null ||
                aiConfigureDeviceDTO.getAlgorithmCodes().isEmpty()){
            return null;
        }
        RequestBody requestBody = RequestBody.create(JSONMediaType, JSON.toJSONString(aiConfigureDeviceDTO));
        Request request = publicPostRequest(getPubUrl() + "/api/operation/removeAiConfigByCodes", requestBody);
        return getClient().newCall(request).execute();
    }

    public Response removeAiConfigByCode(String deviceId, String channelId, String algorithmCode) throws IOException {
        Request request = publicGetRequest(getPubUrl() + "/api/operation/removeAiConfigByCode?deviceId=" + deviceId + "&channelId=" + channelId + "&algorithmCode=" + algorithmCode);
        return getClient().newCall(request).execute();
    }

    /**
     * 添加云存储
     * @param equipmentCameraEntityList
     * @param cloudDays
     * @return
     * @throws IOException
     */
    public Response addCloudSave(List<EquipmentCameraEntity> equipmentCameraEntityList, Integer cloudDays) throws IOException {
        // 设置云存储天数为0 防止中台报错
        List<DeviceIdDto.DeviceIdListDTO> list = new ArrayList<>();
        DeviceIdDto deviceIdDto = new DeviceIdDto();
//        Map<String,Integer> map = new HashMap<>();
//        List<OssServersEntity> ossServersEntityList = ossServersMapper.selectList(new LambdaQueryWrapper<>());
//        AtomicReference<OssServersEntity> ossServersEntity = new AtomicReference<>(new OssServersEntity());
//        ossServersEntityList.forEach(temp->{
//            map.put(temp.getRegionId(),temp.getId());
//            if(temp.getRegionId().equals("430100")){
//                ossServersEntity.set(temp);
//            }
//        });

        for (EquipmentCameraEntity e : equipmentCameraEntityList) {
            DeviceIdDto.DeviceIdListDTO dto = new DeviceIdDto.DeviceIdListDTO();
            dto.setDeviceId(e.getDeviceId());
            dto.setChannelId(e.getChannelId());
            dto.setCloudRecordSaveDays(cloudDays);
            dto.setOssServerId(4);
            //取通道id前六位或者前4位
//            String key = e.getChannelId().substring(0,6);
//            if(map.containsKey(key)){
//                dto.setOssServerId(map.get(key));
//            }else {
//                key = e.getChannelId().substring(0,4)+"00";
//                if(map.containsKey(key)){
//                    dto.setOssServerId(map.get(key));
//                }else {
//                    dto.setOssServerId(ossServersEntityList!=null&&!ossServersEntityList.isEmpty()?
//                            ossServersEntity.get()!=null?ossServersEntity.get().getId():ossServersEntityList.get(0).getId():4);
//                }
//            }
            list.add(dto);
        }
        deviceIdDto.setDeviceIdList(list);
        RequestBody requestBody = RequestBody.create(JSONMediaType, JSON.toJSONString(deviceIdDto));
        Request request = publicPostRequest(getPubUrl() + "/api/ossCloudRecord/addOssDevice", requestBody);
        return getClient().newCall(request).execute();
    }

    /**
     * 取消设备云存储
     *
     * @param equipmentCameraEntityList 参数传输类
     * @return response
     * @throws IOException io异常
     */
    public Response removeCloudSave(List<EquipmentCameraEntity> equipmentCameraEntityList) throws IOException {
        // 设置云存储天数为0 防止中台报错
        List<DeviceIdDto.DeviceIdListDTO> list = new ArrayList<>();
        DeviceIdDto deviceIdDto = new DeviceIdDto();
        for (EquipmentCameraEntity e : equipmentCameraEntityList) {
            DeviceIdDto.DeviceIdListDTO dto = new DeviceIdDto.DeviceIdListDTO();
            dto.setDeviceId(e.getDeviceId());
            dto.setChannelId(e.getChannelId());
            dto.setCloudRecordSaveDays(0);
            list.add(dto);
        }
        deviceIdDto.setDeviceIdList(list);
        RequestBody requestBody = RequestBody.create(JSONMediaType, JSON.toJSONString(deviceIdDto));
        Request request = publicPostRequest(getPubUrl() + "/api/ossCloudRecord/removeOssDevice", requestBody);
        return getClient().newCall(request).execute();
    }

    public Response updateCloudRecordDays(String deviceId, String channelId, Integer cloudDays) throws IOException {
        EquipmentCameraEntity equipment = new EquipmentCameraEntity();
        equipment.setDeviceId(deviceId);
        equipment.setChannelId(channelId);
        List<EquipmentCameraEntity> equipmentCameraPOList = new ArrayList<>();
        equipmentCameraPOList.add(equipment);
        
        removeCloudSave(equipmentCameraPOList);
        return addCloudSave(equipmentCameraPOList, cloudDays);
    }

    /**
     * 开始广播，获取音频流
     *
     * @param deviceId  设备id
     * @param channelId 通道id
     * @return 中台接口返回结果
     */
    public Response getAudioStreamUrls(String deviceId, String channelId, Integer timeout, Boolean broadcastMode) throws IOException {
        String getAudioStreamUrl = "/api/play/broadcast/";

        String url = getPubUrl() + getAudioStreamUrl + deviceId + "/" + channelId + "?timeout=" + timeout + "&broadcastMode=" + broadcastMode;
        Request request = publicGetRequest(url);
        return getClient().newCall(request).execute();

    }

    /**
     * 获取中台设备对讲信令
     *
     * @return response
     */
    public Response getUserInfoURLsUri() throws IOException {
        String getUserInfoURLs = "/api/user/userInfo";
        JSONObject obj = new JSONObject();
        RequestBody requestBody = RequestBody.create(JSONMediaType, obj.toJSONString());
        Request request = publicPostRequest(getPubUrl() + getUserInfoURLs, requestBody);
        return getClient().newCall(request).execute();
    }

    /**
     * 结束广播，停止获取音频流
     *
     * @param deviceId  设备id
     * @param channelId 通道id
     * @return 中台接口返回结果
     */
    public Response stopAudioStreamURLs(String deviceId, String channelId) throws IOException {
        String stopAudioStreamUrl = "/api/play/broadcast/stop/";

        String url = getPubUrl() + stopAudioStreamUrl + deviceId + "/" + channelId;
        Request request = publicGetRequest(url);
        return getClient().newCall(request).execute();
    }


    /**
     * 从中台获取云存储列表
     *
     * @param ossRecordInfo 云存储信息
     * @return response
     * @throws IOException io异常
     */
    public Response getOssList(OssRecordInfo ossRecordInfo) throws IOException {
        RequestBody requestBody = RequestBody.create(JSONMediaType, JSON.toJSONString(ossRecordInfo));
        Request request = publicPostRequest(getPubUrl() + "/api/ossCloudRecord/list", requestBody);
        return getClient().newCall(request).execute();
    }


    /**
     * 重启对应设备录像
     *
     * @return response
     * @throws IOException io异常
     */
    public Response restartRecord(String deviceId,String channelId) throws IOException {
        String quickSnapURLs = "/api/ossCloudRecord/restartRecord";
        Request request = publicGetRequest(getPubUrl() + quickSnapURLs + "?deviceId=" + deviceId + "&channelId=" + channelId);
        return getClient().newCall(request).execute();
    }

    /**
     * 获取中台视频流实时截图
     *
     * @param playUrl 播放地址
     * @return response
     * @throws IOException
     */
    public Response getTimeRealSnap(String playUrl) throws IOException {
        String quickSnapURLs = "/api/operation/getTimeRealSnap";
        Request request = publicGetRequest(getPubUrl() + quickSnapURLs + "?playUrl=" + playUrl);
        return getClient().newCall(request).execute();
    }


    public Response getOssSnap(String videoUrl, Integer timeSec) throws IOException {
        String quickSnapURLs = "/api/operation/cloudMap4Snap";
        Request request = publicGetRequest(getPubUrl() + quickSnapURLs + "?url=" + videoUrl + "&time=" + timeSec);
        return getClient().newCall(request).execute();
    }

    public Response getOssSnapBySnapServer(String videoUrl, Integer timeSec) throws IOException {
        String quickSnapURLs = "/api/operation/getOssSnap";
        Request request = publicGetRequest(getPubUrl() + quickSnapURLs + "?videoUrl=" + videoUrl + "&timeSec=" + timeSec);
        return getClient().newCall(request).execute();
    }

    public Response updateAudio(String deviceId, String channelId, boolean isOpen) throws IOException {
        String url = getPubUrl() + "/api/device/query/channel/update_audio/" + deviceId + "/" + channelId + "?hasAudio=" + isOpen;
        Request request = publicGetRequest(url);
        return getClient().newCall(request).execute();
    }

    /**
     * 获取设备NVR录像
     */
    private String recordUrl = "/api/gb_record/query";

    public Response getRecords(String deviceId, String channelId, String startTime, String endTime) throws IOException {
        Request request = publicGetRequest(getPubUrl() + recordUrl + "/" + deviceId + "/" + channelId + "?startTime=" + startTime + "&endTime=" + endTime);
        return getClient().newCall(request).execute();
    }

    /**
     * 中台设备级联推送
     * @param equipmentPushPO equipmentPushPO
     * @param pushType 推送类型
     * @return
     */
    public Response equipmentPush(EquipmentPushPO equipmentPushPO, String pushType) {
        ObjectMapper objectMapper = new ObjectMapper();
        String jsonString = null;
        Integer index;
        if(pushType.equals("api")){
            index = 2;
            equipmentPushPO.getChannelReduces().get(0).setDeviceId(mclzCatalogId);
            String channelId = equipmentCameraMapper.getPlatformChannelIdByChannelId(equipmentPushPO.getChannelReduces().get(0).getChannelId());
            equipmentPushPO.getChannelReduces().get(0).setChannelId(channelId);
        }else {
            index = 0;
        }
        try {
            jsonString = objectMapper.writeValueAsString(equipmentPushPO);
            log.info("[VideoPlatformComponent] POST请求url[{}], 原始入参: {}, 推送类型: {}", getPubUrl() + UPDATE_CHANNEL_FOR_GB, jsonString, pushType);
            Request request = publicPostRequest(getPubUrl(index) + UPDATE_CHANNEL_FOR_GB,
                    RequestBody.create(MediaType.parse("application/json"), jsonString));
            Response response = getClient().newCall(request).execute();
            log.info("[VideoPlatformComponent] POST请求url[{}], 响应结果: {}",
                    getPubUrl() + UPDATE_CHANNEL_FOR_GB, response.body() == null ? null : response.body().string());
            return response;
        } catch (JsonProcessingException e) {
            log.error("实体类转json发生错误：" + e.getMessage());
        } catch (Exception e) {
            log.error("中台设备级联推送失败! {}", e.getMessage());
        }
        return null;
    }

    /**
     * 中台设备取消推送
     * @param equipmentPushPO equipmentPushPO
     * @param pushType 推送类型
     * @return
     */
    public Response cancelEquipmentPush(EquipmentPushPO equipmentPushPO, String pushType) {
        ObjectMapper objectMapper = new ObjectMapper();
        String jsonString = null;
        Integer index;
        if(pushType.equals("api")){
            index = 2;
            equipmentPushPO.getChannelReduces().get(0).setDeviceId(mclzCatalogId);
            String channelId = equipmentCameraMapper.getPlatformChannelIdByChannelId(equipmentPushPO.getChannelReduces().get(0).getChannelId());
            equipmentPushPO.getChannelReduces().get(0).setChannelId(channelId);
        }else {
            index = 0;
        }
        try {
            jsonString = objectMapper.writeValueAsString(equipmentPushPO);
            log.info("[VideoPlatformComponent] DELETE请求url[{}], 原始入参: {}, 推送类型: {}", getPubUrl(index) + CANCEL_EQUIPMENT_PUSH_URLS, jsonString, pushType);
            Request request = publicDeleteRequest(getPubUrl(index) + CANCEL_EQUIPMENT_PUSH_URLS,
                    RequestBody.create(MediaType.parse("application/json"), jsonString), index);
            Response response = getClient().newCall(request).execute();
            log.info("[VideoPlatformComponent] DELETE请求url[{}], 响应结果: {}, 推送类型: {}",
                    getPubUrl(index) + CANCEL_EQUIPMENT_PUSH_URLS, response.body() == null ? null : response.body().string(), pushType);
            return response;
        } catch (JsonProcessingException e) {
            log.error("实体类转json发生错误：" + e.getMessage());
        } catch (Exception e) {
            log.error("中台设备取消推送失败：{}", e.getMessage());
        }
        return null;
    }

    /**
     * @param platFormId 平台id
     * @param channelId 通道id
     * @param pushType 推送类型
     * @return
     */
    public Response getChannelListGB(String platFormId, String channelId, String pushType) {
        try {
            Integer index;
            if(pushType.equals("api")){
                index = 2;
                channelId = equipmentCameraMapper.getPlatformChannelIdByChannelId(channelId);
            }else {
                index = 0;
            }
            String fullUrl = getPubUrl(index) + CHANNEL_LIST_GB + "?page=1&count=1&query=" + channelId
                    + "&online=&platformId=" + platFormId + "&channelType=";
            log.info("[VideoPlatformComponent] GET请求url[{}], 推送类型: {}", fullUrl, pushType);
            Request request = publicGetRequest(fullUrl, index);
            Response response = getClient().newCall(request).execute();
            ResponseBody responseBody = response.body();
            log.info("[VideoPlatformComponent] GET请求url[{}]响应结果: {}, 推送类型: {}", fullUrl, responseBody == null ? null : responseBody.string(), pushType);
            return response;
        } catch (JsonProcessingException e) {
            log.error("实体类转json发生错误：" + e.getMessage());
        } catch (Exception e) {
            log.error("中台设备取消推送失败：{}", e.getMessage());
        }
        return null;
    }


    /**
     * 分页查询通道
     * 不抛出异常
     *
     * @param deviceId 设备id
     * @param channelId 通道id
     * @param page
     * @param count
     * @return
     */
    public Response channelsListUri(String deviceId, String channelId, int page, int count, String pushType) {
        try {
            // 根据pushType选择平台配置
            Integer index;
            if(pushType.equals("api")){
                index = 2;
                deviceId = mclzCatalogId;
                channelId = equipmentCameraMapper.getPlatformChannelIdByChannelId(channelId);
            }else {
                index = 0;
            }
            String Url =  getPubUrl(index) + channelURLs;

            Url = Url + deviceId + "/" + "channels" + "?page=" + page + "&count=" + count + "&query=" + channelId;
            log.info("[VideoPlatformComponent] GET请求url[{}]", Url);
            Request request = publicGetRequest(Url, 0);
            Response response = getClient().newCall(request).execute();
            return response;
        } catch (JsonProcessingException e) {
            log.error("实体类转json发生错误：" + e.getMessage());
        } catch (Exception e) {
            log.error("中台分页查询通道失败：{}", e.getMessage());
        }
        return null;
    }

    public Boolean channelsSyncUriNew(String deviceId) throws Exception {
        Boolean result = true;
        // 1. 发起初始同步请求
        //2是明厨
        String syncUrl = getPubUrl(2) + syncURLs + deviceId + "/sync";
        RequestBody requestBody = new FormBody.Builder().build();
        Request request = publicPostRequest(syncUrl, requestBody);

        try (Response response = getClient().newCall(request).execute()) {
            String json = response.body().string();
            System.out.println(json);
            // 仅确认请求是否成功发送，无需处理响应体
            if (!response.isSuccessful()) {
                result = false;
                return result;
            }
        }

        // 2. 轮询状态接口，直到 current >= total
        String syncStatusUrl = getPubUrl(2) + syncStatusURLs + deviceId + "/sync_status";
        int maxAttempts = 30; // 最大轮询次数（避免无限循环）
        int attempt = 0;
        final long FIXED_INTERVAL_MS = 500; // 固定间隔500ms（0.5秒）

        while (attempt < maxAttempts) {
            attempt++;
            try (Response response = getClient().newCall(publicGetRequest(syncStatusUrl)).execute()) {
//				if (response.isSuccessful()) {
//					throw new RuntimeException("同步失败");
//				}

                // 3. 解析JSON响应
                String json = response.body().string();
                JsonObject root = JsonParser.parseString(json).getAsJsonObject();
//				if (root.get("code").getAsInt() != 0) {
//					throw new Exception("API error: " + root.get("msg").getAsString());
//				}

                JsonObject data = root.getAsJsonObject("data");
                int current = data.get("current").getAsInt();
                int total = data.get("total").getAsInt();
                boolean syncIng = data.get("syncIng").getAsBoolean();
                // 4. 检查是否完成同步
                if(!syncIng){
                    return true;
                }

                if (total > 0 && current >= total) {
                    return result; // 同步完成，退出方法
                }
                // 5. 未完成时等待
                Thread.sleep(FIXED_INTERVAL_MS);
            }
        }
        return result;
    }


    private static class LazyHolder {
        static final OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .addInterceptor(new UnzippingInterceptorUtil())
                .build();
    }

}
