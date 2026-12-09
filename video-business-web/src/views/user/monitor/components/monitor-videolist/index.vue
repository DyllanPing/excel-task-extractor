<!--
 - @author pany
 - @time 2024/8/16
 - @description 视频监控实况-播放列表
-->
<template>
  <div class="monitor-videolist">
    <monitor-videolist-select
      ref="selectRef"
      :storageType="storageSelectType"
      @changeType="handleChangeType"
    />

    <div class="select-date">
      <div class="select-date-title">请选择回放日期：</div>
      <el-date-picker
        v-model="dateValue"
        align="right"
        type="date"
        :editable="false"
        :clearable="false"
        placeholder="请选择回放日期"
        value-format="yyyy-MM-dd"
        :key="storageSelectType"
        :picker-options="pickerOptions"
        @change="onChangeDate()"
      />
      <div style="margin-left: auto ;" v-if="storageSelectType == 'local'">
        <el-tooltip class="item" effect="dark" content="本地录像受限于设备性能与网络状况，频繁点播可能导致取流异常" placement="bottom-start">
          <i class="el-icon-question"></i>
        </el-tooltip>
      </div>
    </div>
    <div
      v-if="!playBackList.length"
      class="data-empty"
    >
      <vbw-empty 
       :label="isListLoading ? '加载中...' : '暂无数据'"
      />
    </div>
    <div
      v-else
      style="height: calc(100% - 142px)"
    >
      <div class="video-list">
        <div
          v-for="(item, index) in playBackList"
          :class="currentId === item.id ? 'video-item video-item-active' : 'video-item'"
          :key=" item.id + index"
          :style="index === playBackList.length - 1 ? 'margin-bottom: 0;' : ''"
          @click="onSelectToPlay(item)"
        >
          <div class="video-item-left">
            <img
              class="video-item-img"
              :src="require('@/assets/images/monitor/video_default.png')"
              alt=""
            />
            <div class="video-item-time">
              <div class="start-time">{{ "起：" + item.startTime }}</div>
              <div class="end-time">{{ "止：" + item.endTime }}</div>
            </div>
          </div>
          <el-button
          v-if="storageSelectType == 'cloud'"
            class="download-btn"
            @click.stop="onClickDownload(item)"
          />
        </div>
      </div>
      <div class="video-page">
        <el-pagination
          background
          layout="prev, slot, next"
          :page-size="pageInfo.pageSize"
          :total="pageInfo.total"
          :current-page="pageInfo.currentPage"
          @current-change="onPageChange"
        >
          <span class="page-slot">{{ pageInfo.currentPage }}/{{ Math.ceil(pageInfo.total / pageInfo.pageSize) }}</span>
        </el-pagination>
      </div>
    </div>
  </div>
</template>
<script>
import MonitorVideolistSelect from "@/views/user/monitor/components/monitor-videolist-select";

import { getPlayBackList, decryptRecordUrl, getDeviceInfo, getLocalRecord } from "@/api/user/monitor";
import { STATIC } from "@/utils/constant";
import { formatTime } from "@/utils/common/index.js";

let playBackTriggerTime = null

export default {
  props: {
    //播放列表
    videoList: {
      type: Array,
      default: () => [],
    },
    //回放信息
    playBackInfo: {
      type: Object,
      default: () => ({
        total: 0,
        date: "",
        deviceId: "",
      }),
    },
    // 是否拥有编辑权限
    isEditPermission: {
      type: Boolean,
      default: false,
    },
    // 实况侧已经拉过的设备详情
    deviceDetail: {
      type: Object,
      default: null,
    },
  },
  watch: {
    playBackInfo: {
      handler(newVal) {
        this.pageInfo.currentPage = 1;
        this.deviceId = newVal.deviceId;
        this.dateValue = newVal.date;
        this.pageInfo.total = newVal.total;
        this.currentId = newVal.currentId;
        this.getCloudSaveDays();
      },
      deep: true,
    },
    //回放列表
    videoList: {
      handler(newVal) {
        // console.log("videoList ---" , newVal);

        this.allAlayBackList = newVal;
        this.pageInfo.currentPage = 1
        this.pageInfo.total = newVal.length
        this.playBackList = this.allAlayBackList.slice(0, this.pageInfo.pageSize);
      },
    },
  },
  components: {
    MonitorVideolistSelect,
  },
  computed: {
    pickerOptions() {
      return {
        disabledDate: (time) => {
          if(this.storageSelectType == 'local'){
            return false
          }
          const today = new Date();
          const daysAgo = new Date(today.getTime() - this.cloudSaveDays * 24 * 60 * 60 * 1000);
          const defaultJudge = time.getTime() > Date.now();
          const cloudJudge = time.getTime() < daysAgo.getTime();
          return defaultJudge || (this.cloudSaveDays > 0 ? cloudJudge : false);
        },
      };
    },
  },
  data() {
    return {
      //所有回放列表
      allAlayBackList: [],
      //展示的回放列表
      playBackList: [],
      //日期选择
      dateValue: "",
      //云存天数
      cloudSaveDays: 0,
      //当前播放的视频id
      currentId: "",
      //分页数据
      pageInfo: {
        currentPage: 1,
        pageSize: 20,
        total: 0,
      },
      //设备id
      deviceId: "",
      //
      storageSelectType:'cloud',
      //deviceId 
      channelId: "",
      deviceId_: "",
      // 加载中
      isListLoading : false,

      // 切换防抖定时器
      switchTimer:null,
    };
  },
  mounted(){
    this.$eventBus.$on("user::monitor::videoTypeChange", (videoType)=>{
      this.storageSelectType = videoType
    })
  },
  beforeDestroy(){
    this.$eventBus.$off("user::monitor::videoTypeChange")
  },
  methods: {
    /**
     * 获取设备的云存天数。设备详情已由实况侧加载时直接复用。
     */
    getCloudSaveDays() {
      const detail = this.deviceDetail;
      if (detail && String(detail.id) === String(this.deviceId)) {
        this.applyDeviceDetail(detail);
        return;
      }
      if (!this.deviceId) return;
      getDeviceInfo(this.deviceId).then((res) => {
        this.applyDeviceDetail(res.data || {});
      });
    },
    applyDeviceDetail(data) {
      this.cloudSaveDays = data.cloudRecordSaveDays ? Number(data.cloudRecordSaveDays) : 0;
      this.channelId = data.channelId || "";
      this.deviceId_ = data.deviceId || "";
    },
    /**
     * 日期选择
     */
    onChangeDate() {
      //切换日期，重新获取回放列表
      this.pageInfo.currentPage = 1;
      if(this.storageSelectType === 'cloud'){
        this.getPlayBackList();
      }else{
        this.getLocalRecord();
      }
    },
    /**
     * 获取设备回看列表
     */
    getPlayBackList(now = null) {
      // 获取所有回放列表
      let data = {
        dateDay: this.dateValue,
        id: this.deviceId,
        pageNum: 1,
        pageSize: 1000,
      };
      this.playBackList = []
      this.isListLoading = true
      getPlayBackList(data).then((res) => {
        if(now && now != playBackTriggerTime) return // 废弃
        this.isListLoading = false
        this.pageInfo.total = res.data.total;
        this.allAlayBackList = res.data.list.map((item) => {
          return {
            deviceId: this.deviceId,
            id: item.id,
            //从最后一个点号处分割，并去掉最后一个分割的后缀名
            name: item.name.split(".").slice(0, -1).join("."),
            url: decryptRecordUrl(item.recordUrl),
            startTime: item.startTime,
            endTime: item.endTime,
            duration: this.getPlayDuration(item),
            isHistory: true,
            triggerTime: playBackTriggerTime,
          };
        });
        // 展示前20条
        this.playBackList = this.allAlayBackList.slice(0, this.pageInfo.pageSize);
        
        // 更新回放列表 给 progress-bar 组件使用
        this.$eventBus.$emit("user::monitor::updatePlayBackList", {
          list: this.allAlayBackList,
          date: this.dateValue,
        });
      }).finally(() => {
        this.isListLoading = false
      });
    },

    async getLocalRecord(now = null){
      this.playBackList = []
      this.isListLoading = true
      // 本地回放列表
      let date = this.dateValue ? this.dateValue : formatTime(new Date(), "yyyy-MM-dd");
      let  res
      try{
        res = await getLocalRecord(this.deviceId_ ,this.channelId, {
          startTime:`${date} 00:00:00`,
          endTime: `${date} 23:59:59`,
        })
      }finally{
        this.isListLoading = false
      }
      if(now && now != playBackTriggerTime) return
      this.allAlayBackList =res.data ? res.data?.recordList?.map((item) => {
        return {
          id: item.deviceId + item.startTime,
          deviceId: this.deviceId,
          // 从最后一个点号处分割，并去掉最后一个分割的后缀名
          name: item.name,
          url: '',
          startTime: item.startTime,
          endTime: item.endTime,
          duration: this.getPlayDuration(item),
          isHistory: true,
          isLocal: true,
          triggerTime: playBackTriggerTime,
        };
      }) : [];
      this.pageInfo.total = this.allAlayBackList.length
      // 展示前20条
      this.playBackList = this.allAlayBackList.slice(0, this.pageInfo.pageSize);
      // 更新回放列表 给 progress-bar 组件使用
      this.$eventBus.$emit("user::monitor::updatePlayBackList", {
        list: this.allAlayBackList,
        date: this.dateValue ? this.dateValue : formatTime(new Date(), "yyyy-MM-dd"),
      });
      
    },

    /**
     * 获取播放时长
     * @param item
     * @returns {number}
     */
    getPlayDuration(item) { 
      let startTime = new Date(item.startTime);
      let endTime = new Date(item.endTime);
      let duration = (endTime.getTime() - startTime.getTime()) / 1000;
      return duration;
    },
    /**
     * 下载视频
     * @param item
     */
    onClickDownload(item) {
      if (!this.isEditPermission) {
        this.$message.error(STATIC.NO_AUTH_TIP);
        return;
      }
      window.open(item.url);
    },
    /**
     *  分页切换
     * @param val
     */
    onPageChange(val) {
      this.pageInfo.currentPage = val;
      //分页获取回放列表
      const start = (val - 1) * this.pageInfo.pageSize;
      const end = val * this.pageInfo.pageSize;
      this.playBackList = this.allAlayBackList.slice(start, end);
    },
    /**
     *  选择播放
     * @param item
     * @param index
     */
    onSelectToPlay(item) {
      // console.log("onSelectToPlay item" , {...item});

      this.currentId = item.id;
      // 交由 progress-bar：对齐时间轴并带上裁剪后的 newStartTime 再开播
      this.$eventBus.$emit("user::monitor::playCurrentVideoId", item.id);
    },
    /**
     * 切换存储
     * @param type
     */
    handleChangeType(type){
      this.storageSelectType = type;
      if(this.switchTimer){
        clearTimeout(this.switchTimer);
        this.switchTimer = null
        return
      }
      this.switchTimer = setTimeout(()=>{
        const now = new Date().getTime()
        this.switchTimer = null
        playBackTriggerTime = now
        this.$eventBus.$emit("user::monitor::playBackTriggerTime", now);
        if(type === 'cloud'){
          this.getPlayBackList(now);
        }else{
          this.getLocalRecord(now);
        }
      }, 500)
    }
  },
};
</script>
<style scoped lang="scss">
.monitor-videolist {
  width: 100%;
  height: 100%;
  padding: 0 24px;
  .select-date {
    display: flex;
    align-items: center;
    margin: 24px 0;
    height: 34px;
    &-title {
      font-weight: 400;
      font-size: 14px;
      color: #000000d9;
    }
  }
  .video-list {
    height: calc(100% - 56px);
    overflow: auto;
    .video-item-active {
      background: #ebf1ff !important;
      border: 1px solid #2d68f6;
    }
    .video-item {
      height: 88px;
      background: #f6f7f9;
      border-radius: 3px;
      display: flex;
      align-items: center;
      justify-content: space-between;
      padding: 0 16px;
      margin-bottom: 16px;
      &-left {
        display: flex;
        align-items: center;
        .video-item-img {
          width: 90px;
          height: 64px;
          margin-right: 16px;
        }
        .video-item-time {
          display: flex;
          flex-direction: column;
          align-items: center;
          .start-time {
            font-weight: 400;
            font-size: 14px;
            color: #000000d9;
            margin-bottom: 5px;
          }
          .end-time {
            font-weight: 400;
            font-size: 14px;
            color: #000000d9;
            margin-top: 5px;
          }
        }
      }
      .download-btn {
        width: 32px;
        height: 32px;
        background: url("~@/assets/images/monitor/video_download.png") no-repeat;
        background-size: 100%;
        border: none;
        float: right;
      }
    }
  }
  .video-page {
    height: 32px;
    margin: 12px 0;
    float: right;
    .page-slot {
      text-align: center;
    }
  }
  .data-empty {
    height: calc(100% - 138px);
  }
}
</style>
<style>
.el-date-table td.today span {
  color: #2d68f6;
}
.el-date-table td.current:not(.disabled) span {
  background-color: #2d68f6;
}
</style>
