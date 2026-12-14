<!--
 - @author pany
 - @time 2024/8/20
 - @description 视频监控-实况播放
-->
<template>
  <div class="monitor-fact">
    <div class="monitor-fact-header">
      <div class="play-type">
        <button
          :class="playType === 'fact' ? 'play-fact-on' : 'play-fact-off'"
          @click="onPlayFact"
        >
          实况
        </button>
        <button
          :class="playType === 'back' ? 'play-back-on' : 'play-back-off'"
          @click="onPlayBack"
        >
          回放
        </button>
      </div>
      <div
        v-if="deviceName"
        class="device-brief"
      >
        <img
          class="device-brief__icon"
          :src="require('@/assets/images/monitor/monitor_device.png')"
          alt=""
        />
        <span class="device-brief__name">{{ deviceName }}</span>
        <vbw-tag
          v-if="deviceStatusText"
          background
          :text="deviceStatusText"
        />
        <span
          v-if="String(deviceOnline) === '0' && offlineTime"
          class="device-brief__time"
        >
          {{ "离线时间：" + offlineTime }}
        </span>
      </div>
      <div class="play-btns">
        <el-button
          size="medium"
          :loading="audioSwitching"
          @click="onToggleAudio"
        >
          {{ audioActionLabel }}
        </el-button>
        <monitor-device-info
          ref="deviceInfo"
          :video-id="playInfoLocal.deviceId"
          :editable="isEditPermission"
          @loaded="onDeviceDetailLoaded"
          @rename="onDeviceRename"
        />
        <el-button
          v-if="playInfoLocal.deviceId"
          size="medium"
          @click="onShowAlgorithmConfig"
        >
          算法配置
        </el-button>
        <!-- 平台推送主按钮 -->
        <el-dropdown
          v-if="hasPlatformPush"
          class="push-dropdown"
          trigger="click"
          @command="onPushCommand"
        >
          <el-button
            type="primary"
            size="medium"
            class="play-btn-primary"
          >
            <i class="el-icon-s-promotion"></i>
            平台推送
            <i class="el-icon-arrow-down el-icon--right"></i>
          </el-button>
          <el-dropdown-menu slot="dropdown">
            <el-dropdown-item
              v-if="meiTuan"
              command="meituan"
            >
              {{ isMeituanBinded ? "解绑美团" : "上美团" }}
            </el-dropdown-item>
            <el-dropdown-item
              v-if="isCanPushMarket && isEditPermission"
              command="market"
            >
              {{ ifPushed == 1 ? "推送详情" : "推送市监局" }}
            </el-dropdown-item>
            <el-dropdown-item
              v-if="tbShanGou"
              command="taobao"
            >
              {{ isTbShanGouBinded ? "解绑淘宝" : "上淘宝闪购" }}
            </el-dropdown-item>
          </el-dropdown-menu>
        </el-dropdown>
      </div>
    </div>
    <!-- 平台推送弹窗（入口已收敛至下拉菜单，仅复用弹窗能力） -->
    <div class="dialog-anchor">
      <push-market-dialog
        ref="pushMarket"
        :device-push-market="devicePushMarket"
        :if-pushed.sync="ifPushed"
      />
      <monitor-meituan
        ref="meituan"
        :device-id="playInfoLocal.deviceId"
        :user-id="resolvedPushUserId"
        :is-meituan-binded.sync="isMeituanBinded"
      />
      <monitor-taobao
        ref="taobao"
        :device-id="playInfoLocal.deviceId"
        :user-id="resolvedPushUserId"
        :is-taobao-binded.sync="isTbShanGouBinded"
      />
    </div>
    <!-- 算法配置抽屉 -->
    <algorithm-config-drawer ref="algorithmConfig" />
    <!--- 播放器 --->
    <div class="monitor-fact-content">
      <vbw-player
        ref="playerBack"
        :id="playInfoLocal.id"
        :playbackUrl="playInfoLocal.url"
        :name="playInfoLocal.name"
        :isHistory="playInfoLocal.isHistory"
        :isLocal="playInfoLocal.isLocal ? true : false"
        :newStartTime="playInfoLocal.newStartTime"
        :reconnectParams="reconnectParams"
        :stream="playInfoLocal.stream || ''"
      />
      <!--- 播放切换 --->
      <div class="play-switch">
        <img
          class="play-switch-btn"
          :src="require('@/assets/images/monitor/play_prev.png')"
          @click="onPlayPrev"
        />
        <img
          class="play-switch-btn"
          :src="require('@/assets/images/monitor/play_next.png')"
          @click="onPlayNext"
        />
      </div>
    </div>
    <div
      class="monitor-fact-progress"
      v-if="playInfoLocal.isHistory"
    >
      <!--  通过事件总线 更新回放列表 & 控制视频进度 -->
      <progress-bar />
    </div>
  </div>
</template>

<script>
import ProgressBar from "../monitor-progress-bar/index.vue";
import PushMarketDialog from "./PushMarketDialog.vue";
import MonitorMeituan from "./MonitorMeituan.vue";
import MonitorTaobao from "./MonitorTaobao.vue";
import AlgorithmConfigDrawer from "./AlgorithmConfigDrawer.vue";
import MonitorDeviceInfo from "../monitor-device-info/index.vue";
import { getLocalPlayback , setSeek} from "@/api/user/monitor";
import { updateAudio } from "@/api/admin/device";
export default {
  components: {
    ProgressBar,
    PushMarketDialog,
    MonitorMeituan,
    MonitorTaobao,
    AlgorithmConfigDrawer,
    MonitorDeviceInfo,
  },
  props: {
    //播放信息
    playInfo: {
      type: Object,
      default: () => ({
        id: "",
        name: "",
      }),
    },
    //播放类型 fact:实况 back:回放
    playType: {
      type: String,
      default: "fact",
    },
    // 是否拥有编辑权限
    isEditPermission: {
      type: Boolean,
      default: false,
    },
    // 当前设备名称，单画面时展示在工具条
    deviceName: {
      type: String,
      default: "",
    },
    // 当前设备在线状态
    deviceOnline: {
      type: [String, Number, Boolean],
      default: "",
    },
    // 离线时间
    offlineTime: {
      type: String,
      default: "",
    },
    /** 设备所属用户 ID（管理端来自列表；企业端可为空，按当前登录用户查资源包） */
    userId: {
      type: [String, Number],
      default: "",
    },
  },
  created() {
    // 初始化本地副本，避免直接修改 prop
    this.playInfoLocal = { ...this.playInfo };
  },
  computed: {
    audioActionLabel() {
      return this.audioEnabled ? "关闭音频" : "打开音频";
    },
    deviceStatusText() {
      const dict = this.$store.getters.dict && this.$store.getters.dict.onlineStatus;
      if (!dict || this.deviceOnline === "" || this.deviceOnline === false) return "";
      return dict[this.deviceOnline] || "";
    },
    // 是否存在可用的平台推送能力
    hasPlatformPush() {
      // 推送市监局仅有编辑权限时可执行，成功后仍可再次进入并更改
      const marketAvailable = this.isCanPushMarket && this.isEditPermission;
      return !!(this.meiTuan || marketAvailable || this.tbShanGou);
    },
    resolvedPushUserId() {
      return this.devicePushMarket.userId || this.userId || "";
    },
  },
  data() {
    return {
      // 是否可以推送市监局
      isCanPushMarket: false,
      // 是否已推送
      ifPushed: 0,
      // 推送市监局需要的数据
      devicePushMarket:{
        id:"",
        name:"",
        userId: "",
      },
      // 本地播放信息副本，基于 prop 初始化
      playInfoLocal: {},

      meiTuan:false,
      isMeituanBinded: false,
      
      tbShanGou: false,
      isTbShanGouBinded: false,
      // 当前摄像头音频是否已开启
      audioEnabled: false,
      // 音频接口使用的设备编号、通道编号，来自设备详情
      audioDeviceId: "",
      audioChannelId: "",
      audioSwitching: false,
      reconnectParams:null, // 录像重连参数
      playBackTriggerTime:null, // 回放列表点击时间
    };
  },
  watch: {
    //设备信息
    playInfo: {
      async handler(newVal, oldVal) {

        //  回放逻辑 回放防乱序 本地与云存频繁切换  
        if (
          newVal.triggerTime &&
          oldVal.triggerTime &&
          newVal.triggerTime < oldVal.triggerTime
        ) {
          return;
        }
        // 计算有效 oldVal
        const effectiveOld =
          newVal.isHistory && oldVal.isHistory
          ? { ...oldVal, ...this.playInfoLocal }
          : {};
        
        this.$eventBus.$emit("components::vbw-player::changeIsLoading", false);         
        // 回放逻辑 特别处理视频的进度条没命中  当回放列表为空时  & 或有一方为空恰好切换到这一方时
        if (newVal.isEmpty) {
          this.playInfoLocal = {
            ...effectiveOld,
            url: "",
            stream: effectiveOld.stream,
          };
          return;
        }
        // 回放逻辑
        if (newVal.duration) {
          this.$refs.playerBack.startPlayBack(newVal.duration);
        }
        // 实况逻辑 默认更新本地副本为新值（浅拷贝，防止后续修改影响到 prop）
        if(!newVal.isHistory && newVal.online != 1) {
          this.playInfoLocal = { ...newVal , id:''};
        }else{
          this.playInfoLocal = { ...newVal };
        }

        // 如果 不是同一个监控设备 或者 是本地录像且新值为空 需要做重新获取数据或复用
        const needReloadDevice =
         newVal.deviceId !== effectiveOld.deviceId ||
        (newVal.isLocal && newVal.url === "");

        if (!needReloadDevice) return;

        // 回放逻辑 重用旧值防 短时拿同一个流 后端报错
        if (
          effectiveOld.isLocal &&
          newVal.id === effectiveOld.id
        ) {
          this.playInfoLocal = {
            ...newVal,
            url: effectiveOld.url,
            stream: effectiveOld.stream,
          };
          return;
        }
        try{
          // 更换设备时复用已加载的设备详情，本地录像再取流
          const {deviceId , channelId } =  await this.deviceInfoInit(newVal.deviceId)
          if (this.playInfoLocal.deviceId !== newVal.deviceId) return;
          // 新值不是本地录像
          if(!newVal.isLocal) return
          // 本地录像播放时获取设备的视频流
          const { url , stream } = await this.getLocalPlayback(newVal ,deviceId , channelId)
          this.reconnectParams = {
            deviceId,
            channelId,
            startTime: newVal.startTime,
            endTime: newVal.endTime,
          }
          // 本地录像播放时 视频流 赋值给 播放信息
          this.playInfoLocal = {
            ...newVal,
            url,
            stream,
          }
          if( this.playInfoLocal.newStartTime  &&  this.playInfoLocal.newStartTime != 0){
              await setSeek(stream ,  this.playInfoLocal.newStartTime);
          }
        }catch(err){
            this.$message.error("网络错误")
            console.log(err)
        }

      },
      deep: true,
    },
  },
  methods: {
    /**
     * 设备详情只在设备信息组件里请求一次，这里同步推送和音频状态
     */
    onDeviceDetailLoaded(data) {
      if (!data) return;
      this.meiTuan = data.meiTuan || false;
      this.isMeituanBinded = data.isMeituan || false;
      this.tbShanGou = data.pushMclz || false;
      this.isTbShanGouBinded = !!data.taobaoFlashResourceId;
      this.isCanPushMarket = data.pushMclz || false;
      this.ifPushed = data.pushStatus || 0;
      this.devicePushMarket.id = data.id || "";
      this.devicePushMarket.name = data.name || "";
      this.devicePushMarket.userId = data.userId || this.userId || "";
      this.applyAudioState(data);
      this.$emit("device-detail", data);
    },
    /**
     * 设备名称修改后同步头部和设备树
     */
    onDeviceRename(name, id) {
      this.devicePushMarket.name = name;
      this.$parent.updateDeviceName(name, id);
    },
    /**
     * 平台推送下拉菜单点击
     * @param {String} command meituan:上美团 market:推送市监局 taobao:上淘宝闪购
     */
    onPushCommand(command) {
      this.devicePushMarket.userId = this.resolvedPushUserId;
      const handlers = {
        meituan: () => this.$refs.meituan.onMeituanClick(),
        market: () => this.$refs.pushMarket.onPushMarketBtnClick(),
        taobao: () => this.$refs.taobao.onTaobaoClick(),
      };
      if (handlers[command]) handlers[command]();
    },
    /**
     * 显示算法配置
     */
    onShowAlgorithmConfig() {
      if (!this.playInfoLocal.deviceId) {
        this.$message.warning("缺少设备标识");
        return;
      }
      this.$refs.algorithmConfig.open({
        name: this.playInfoLocal.name,
        deviceId: this.playInfoLocal.deviceId,
        readonly: !this.isEditPermission,
      });
    },
    /**
     * 实况播放
     */
    onPlayFact() {
      if (this.playType !== "fact") {
        this.$emit("selectPlayType", "fact");
      }
    },
    /**
     * 回放播放
     */
    onPlayBack() {
      if (this.playType !== "back") {
        this.$emit("selectPlayType", "back");
      }
    },
    /**
     * 播放上一条
     */
    onPlayPrev() {
      const nextIndex = (this.playInfoLocal.index || 0) - 1;
      this.$emit("playByIndex", nextIndex);
    },
    /**
     * 播放下一条
     */
    onPlayNext() {
      const nextIndex = (this.playInfoLocal.index || 0) + 1;
      this.$emit("playByIndex", nextIndex);
    },
    applyAudioState(data) {
      if (!data) return;
      this.audioEnabled = data.audioEnabled === true;
      this.audioDeviceId = data.deviceId || "";
      this.audioChannelId = data.channelId || "";
    },

    /**
     * 按当前音频状态打开或关闭，提交前二次确认
     */
    onToggleAudio() {
      if (this.audioSwitching) return;
      if (!this.audioDeviceId || !this.audioChannelId) {
        this.$message.warning("缺少设备编号或通道编号，无法设置音频");
        return;
      }
      const isOpen = this.audioEnabled !== true;
      const actionText = isOpen ? "打开" : "关闭";
      const deviceName = this.playInfoLocal.name || this.devicePushMarket.name || this.audioDeviceId;
      this.$confirm(`确定${actionText}设备「${deviceName}」的音频吗？`, "提示", {
        type: "warning",
      })
        .then(() => {
          this.submitAudioSwitch(isOpen);
        })
        .catch(() => {});
    },

    submitAudioSwitch(isOpen) {
      const deviceId = this.audioDeviceId;
      const channelId = this.audioChannelId;
      this.audioSwitching = true;
      updateAudio({
        deviceId: [deviceId],
        channelId: [channelId],
        isOpen,
      })
        .then((res) => {
          if (this.audioDeviceId !== deviceId || this.audioChannelId !== channelId) return;
          this.audioEnabled = isOpen;
          const deviceInfo = this.$refs.deviceInfo;
          if (deviceInfo && deviceInfo.loadedData) {
            deviceInfo.loadedData.audioEnabled = isOpen;
          }
          const tip = typeof res.data === "string" && res.data ? res.data : "设置成功";
          this.$message.success(tip);
        })
        .finally(() => {
          this.audioSwitching = false;
        });
    },

    /**
     * 更换设备时读取已缓存的设备详情，拿到本地录像需要的设备编号和通道编号
     */
    async deviceInfoInit(deviceId_) {
      this.audioDeviceId = "";
      this.audioChannelId = "";
      const detail = await this.$refs.deviceInfo.load(deviceId_);
      if (!detail) {
        throw new Error("缺少设备信息");
      }
      return {
        deviceId: detail.deviceId,
        channelId: detail.channelId,
      };
    }, 
    /**
     *  本地录像播放时获取设备的视频流
     */
    async getLocalPlayback(newVal , deviceId , channelId ){
      this.$eventBus.$emit("components::vbw-player::changeIsLoading", true);
      try{
        const playbackRes = await getLocalPlayback( deviceId, channelId, {
          startTime: newVal.startTime,
          endTime: newVal.endTime,
        })
        const url = playbackRes.data[document.location.protocol.includes("https") ? "wss_flv" : "ws_flv"];
        const stream = playbackRes.data.stream;
        return {
          url,
          stream,
        }
      }catch(err){
        console.log(err)
        return 
      }finally{
        this.$eventBus.$emit("components::vbw-player::changeIsLoading", false);
      }
      
    },


  },
};
</script>

<style scoped lang="scss">
.monitor-fact {
  width: 100%;
  height: 100%;
  padding: 12px 16px 8px;
  display: flex;
  flex-direction: column;
  box-sizing: border-box;
  .dialog-anchor {
    display: none;
  }
  &-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    flex-shrink: 0;
    gap: 16px;
    .device-brief {
      flex: 1;
      min-width: 0;
      display: flex;
      align-items: center;
      gap: 8px;
      &__icon {
        width: 40px;
        height: 40px;
        flex-shrink: 0;
      }
      &__name {
     
        max-width: 200px;
        overflow: hidden;
        white-space: nowrap;
        text-overflow: ellipsis;
        font-size: 16px;
        font-weight: 500;
        color: #000000d9;
      }
      &__time {
        flex-shrink: 0;
        font-size: 14px;
        color: #000000d9;
      }
    }
    .play-btns {
      display: flex;
      align-items: center;
      flex-shrink: 0;
      gap: 12px;
      ::v-deep .el-button {
        height: 32px;
        margin: 0;
        padding: 0 16px;
        border-radius: 4px;
        border: 1px solid #dcdfe6;
        background: #ffffff;
        color: #1d2129;
        font-size: 14px;
        font-weight: 400;
        line-height: 30px;
        &.el-button--primary {
          padding: 0 16px;
          border-color: #2d68f6;
          background: #2d68f6;
          color: #ffffff;
          .el-icon-s-promotion {
            margin-right: 6px;
            font-size: 14px;
          }
          .el-icon-arrow-down {
            margin-left: 6px;
            font-size: 12px;
          }
        }
      }
    }

    .play-type {
      flex-shrink: 0;
      height: 32px;
      padding: 2px;
      background: #ffffff;
      border: 1px solid #e5e6eb;
      border-radius: 16px;
      display: flex;
      .play-btn {
        min-width: 56px;
        height: 26px;
        padding: 0 12px;
        border: none;
        border-radius: 13px;
        font-weight: 400;
        font-size: 14px;
        line-height: 26px;
        cursor: pointer;
      }
      .play-fact-on,
      .play-back-on {
        @extend .play-btn;
        background: #f2f3f5;
        color: #1d2129;
      }
      .play-fact-off,
      .play-back-off {
        @extend .play-btn;
        background: transparent;
        color: #4e5969;
      }
    }
  }
  &-content {
    flex: 1;
    min-height: 0;
    margin-top: 12px;
    display: flex;
    position: relative;
    align-items: stretch;
    ::v-deep .vbw-player {
      width: 100%;
      height: 100%;
    }
    .play-switch {
      display: flex;
      justify-content: space-between;
      position: absolute;
      width: 100%;
      top: 50%;
      transform: translateY(-50%);
      padding: 0 32px;
      pointer-events: none;
      &-btn {
        width: 72px;
        height: 72px;
        cursor: pointer;
        pointer-events: auto;
      }
    }
  }
  &-progress {
    flex-shrink: 0;
    margin-top: 8px;
    height: 72px;
    background: #f7f8f9;
    background-image: linear-gradient(180deg, #989fb01a 0%, #c1d2e300 100%, #c1d2e300 100%);
  }
}
</style>
