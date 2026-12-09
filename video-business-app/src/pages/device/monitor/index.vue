<template>
<!--
	视频播放器
	  实时视频：1、非全屏状态。播放/暂停(电源按钮)，声音，喊话，截图，全屏
			   2、全屏状态。声音，截图，喊话，退出全屏
	  回看视频：1、非全屏状态。播放/暂停，倍速，声音，截图，全屏
			   2、全屏状态。播放/暂停，倍速，声音，截图，退出全屏
-->
  <!--监控-->
  <view class="monitor-container">
    <!--内容-->
    <view class="content">
      <!--实时监控-->
      <realtime-monitor
        ref="realtimeMonitor"
        v-if="currentTab !== STATIC_REPLAY"
        :videoId="videoId"
        :broadcastStatus="broadcastStatus"
        :isEditPermission="isEditPermission"
        :meituan="meituan"
        :isCanPushMarket="isCanPushMarket"
        :isMeituanBinded="isMeituanBinded"
        :isMarketBinded="isMarketBinded"
        :isTaobaoBinded="isTaobaoBinded"
        :macAddress="macAddress"
        @voiceControl="onVoiceControl"
        @voicingControl="onVoicingControl"
        @changeTab="onChangeTab"
      />
    </view>

    <!--与render.js响应-->
    <view
      :broadcastUrl="broadcastUrl"
      :change:broadcastUrl="broadcast.bindChangeBroadcastUrl"
    />
    <!-- 上美团 -->
    <CompUpMeituan
      :visible="meituanVisible"
      @update:visible="meituanVisible = $event"
      :video-id="videoId"
      :isOverTime="isOverTime"
      @cancel="handleMeituanCancel"
      @bind-success="handleBindSuccess"
      @unbind-success="handleUnbindSuccess"
    />

    <!-- 上市场监管局 -->
    <CompPushMarket
      :visible="pushMarketVisible"
      :openMode="pushMarketOpenMode"
      @update:visible="pushMarketVisible = $event"
      :device-push-market="devicePushMarket"
      @bind-success="handlePushMarketBindSuccess"
    />

    <CompPushTaobao
      :visible="taobaoVisible"
      @update:visible="taobaoVisible = $event"
      :video-id="videoId"
      @cancel="()=>{}"
      @bind-success="handleTaobaoBindSuccess"
      @unbind-success="handleTaobaoUnbindSuccess"
    />

    
    <!-- 市监局推送确认弹窗 -->
    <u-modal
      :show="pushConfirmVisible"
      title="市监局推送确认"
      showCancelButton
      confirmText="推送"
      cancelText="取消"
      @confirm="confirmPush"
      @cancel="cancelPush"
    >
      <view class="slot-content">
        <view class="confirm-text">
          您即将推送所选视频至市监局平台，请确认视频内容准确无误、符合相关规定。是否确认推送？
        </view>
        <view class="confirm-checkbox">
          <u-checkbox-group v-model="dontRemindGroup">
            <u-checkbox
              label="下次不在提醒"
              name="checked"
              shape="circle"
            ></u-checkbox>
          </u-checkbox-group>
        </view>
      </view>
    </u-modal>
  </view>
</template>

<script>
import RealtimeMonitor from "@/pages/device/monitor/components/realtime-monitor/index.vue";
import VideoReplay from "@/pages/device/monitor/components/video-replay/index.vue";
import CompUpMeituan from "@/pages/device/monitor/components/comp-up-meituan/index.vue";
import CompPushMarket from "@/pages/device/monitor/components/comp-push-market/index.vue";
import CompPushTaobao from "@/pages/device/monitor/components/comp-push-taobao/index.vue";

import { getDeviceInfo, startBroadcast, stopBroadcast , updateReminder} from "@/api/device/monitor";
import { toast } from "@/plugins/message";
import { STATIC } from "@/utils/constant";

export default {
  name: "DeviceMonitor",
  components: {
    RealtimeMonitor,
    VideoReplay,
    CompUpMeituan,
    CompPushMarket,
    CompPushTaobao
  },
  data() {
    return {
      // tabBar列表
      STATIC_TAB_BAR_LIST: [
        {
          text: "实时监控",
          activeIcon: "/static/images/device/monitor/icon_monitor_active.png",
          inactiveIcon: "/static/images/device/monitor/icon_monitor_normal.png",
        },
        {
          text: "录像回看",
          activeIcon: "/static/images/device/monitor/icon_playback_active.png",
          inactiveIcon: "/static/images/device/monitor/icon_playback_normal.png",
        },
        {
          text: "AI预警",
          activeIcon: "/static/images/device/monitor/icon_warning_active.png",
          inactiveIcon: "/static/images/device/monitor/icon_warning_normal.png",
        },
        {
          text: "AI配置",
          activeIcon: "/static/images/device/monitor/icon_deploy_active.png",
          inactiveIcon: "/static/images/device/monitor/icon_deploy_normal.png",
        },
      ],
      // 选中tabBar
      currentTab: 0,
      // 是否云台控制中
      isControl: false,
      // 视频编号
      videoId: "",
      // 设备编号
      deviceId: "",
      // 通道编号
      channelId: "",
      // 设备mac地址
      macAddress: "",
      // 云存保存天数
      cloudRecordSaveDays: 30,
      // 喊话状态
      broadcastStatus: this.STATIC_CODE_DISCONNECT,
      // 喊话链接
      broadcastUrl: "",
      // 分组权限
      permissionLevel: 0,
      // 上美团
      meituanVisible: false,

      // 美团入口
      meituan: false,
      // 上美团参数
      isOverTime: false,

      // 上市场监管局
      pushMarketVisible: false,
      reminder: false,
      isCanPushMarket:false,
      devicePushMarket:{
        id: '',
        name: ''
      },
      // 市监局推送确认弹窗
      pushConfirmVisible: false,
      // 不再提醒
      dontRemindGroup: [],
    
      // 上淘宝
      taobaoVisible: false,

      // 上市场监管局弹窗打开模式
      pushMarketOpenMode: 'push',

      // 各平台绑定状态
      isMeituanBinded: false,
      isMarketBinded: false,
      isTaobaoBinded: false,
    };
  },
  computed: {
    // tabBar列表
    tabBarList() {
      if (this.permissionLevel === 2) return this.STATIC_TAB_BAR_LIST.filter((item) => item.text !== "AI配置");
      return this.STATIC_TAB_BAR_LIST;
    },
    // 当前分组是否拥有编辑权限
    isEditPermission() {
      return this.permissionLevel !== 2;
    },
    // 是否有弹窗遮挡（subNVue 原生层始终在 webview 之上，需主动隐藏）
    // isOverlayVisible() {
    //   return (
    //     this.meituanVisible ||
    //     this.pushMarketVisible ||
    //     this.taobaoVisible ||
    //     this.pushConfirmVisible
    //   );
    // },
  },
  watch: {
    // 监听喊话状态变化
    broadcastStatus(newVal) {
      uni.$emit("video::changeBroadcastStatus", newVal);
    },
    // isOverlayVisible(visible) {
    //   this.toggleVideoSubNVue(!visible);
    // },
  },
  beforeCreate() {
    // 实时监控
    this.STATIC_REALTIME = 0;
    // 录像回看
    this.STATIC_REPLAY = 1;
    // AI预警
    this.STATIC_WARNING = 2;
    // AI配置
    this.STATIC_DEPLOY = 3;
    // 喊话断开
    this.STATIC_CODE_DISCONNECT = -1;
    // 喊话连接中
    this.STATIC_CODE_CONNECTING = 0;
    // 喊话中
    this.STATIC_CODE_SHOUTING = 1;
    // 释放资源
    this.STATIC_CODE_RELEASE = -2;
  },
  onLoad(option) {
    this.permissionLevel = Number(option.permissionLevel);
    // 获取设备信息
    this.videoId = option.videoId;
    this.getDeviceInfo();

    // 监听上美团事件
    uni.$on("openUpMeituan", this.showMeituanPopup);
    // 监听上市场监管局事件
    uni.$on("openPushMarket", this.showPushMarketPopup);
    // 监听推送淘宝闪购
    uni.$on("openPushTaobao", this.showPushTaobaoPopup);
  },
  onShow() {
    this.currentTab = 0;
    uni.$emit("tabControl", 0);
    setTimeout(() => {
      uni.$emit('video::playControl');
    }, 500);
  },
  onUnload() {
    this.stopBroadcast();
    // 移除事件监听
    uni.$off("openUpMeituan");
    uni.$off("openPushMarket");
    uni.$off("openPushTaobao");
  },
  methods: {
    /**
     * 弹窗显示时隐藏顶部视频 subNVue，避免原生层遮挡 u-popup
     * @param show 是否显示视频 subNVue
     */
    toggleVideoSubNVue(show) {
      // #ifdef APP-PLUS
      const subNVue = uni.getSubNVueById("video");
      if (!subNVue) return;
      show ? subNVue.show() : subNVue.hide();
      // #endif
    },
    /**
     * 市监局推送/重新推送成功后刷新设备信息
     */
    async handlePushMarketBindSuccess() {
      await this.getDeviceInfo();
    },
    /**
     * tabBar切换
     * @param e 值
     */
    onChangeTab(e) {
      if (this.currentTab !== e) {
        // 切换tab时关闭喊话
        this.stopBroadcast();
        this.currentTab = e;

        if( e == 1 ){
          uni.navigateTo({
            url: `/pages/device/monitor/video-replay/index?videoId=${this.videoId}&permissionLevel=${this.permissionLevel}`,
            events: {
              // 监听AI预警以及AI配置返回事件dfdsffdfvdffdsfdsdwdsfwefdsfwefd
              back: () => {
                this.onChangeTab(0);
              },
            },
          });
          return 
        }

        // 如果为AI预警或者AI配置，进行页面跳转
        if ([this.STATIC_WARNING, this.STATIC_DEPLOY].includes(this.currentTab)) {
          const list = {
            [this.STATIC_WARNING]: "warning",
            [this.STATIC_DEPLOY]: "deploy",
          };
          uni.navigateTo({
            url: `/pages/device/${list[this.currentTab]}/index?
            equipmentId=${this.videoId}&deviceId=${this.deviceId}&channelId=${this.channelId}`,
            events: {
              // 监听AI预警以及AI配置返回事件
              back: () => {
                this.onChangeTab(0);
              },
            },
          });
        }
      }
    },
    /**
     * 获取设备信息
     */
    getDeviceInfo() {
      getDeviceInfo({ videoId: this.videoId }).then((res) => {
        this.deviceId = res.data.deviceId;
        this.channelId = res.data.channelId;
        this.cloudRecordSaveDays = res.data.cloudRecordSaveDays;

        this.macAddress = res.data.macAddress || '';

        this.meituan = res.data.meiTuan;
        this.isOverTime = res.data.isOverTime;

         // 校验是否可以推送市监局
        this.isCanPushMarket = res.data.pushMclz || false;

        this.isMeituanBinded = Boolean(res.data.isMeituan);
        this.isMarketBinded = String(res.data.pushStatus) !== '0';
        this.isTaobaoBinded = Boolean(res.data.taobaoFlashResourceId);
        
        this.pushMarketOpenMode = res.data.pushStatus == '0' ? 'push' : 'detail';

        this.reminder = res.data.reminder || false;

        this.pushConfirmVisible = res.data.pushMclz && res.data.pushStatus == '0' && this.reminder;

        // 初始化推送市监局需要的数据
        this.devicePushMarket.id = res.data.id || "";
        this.devicePushMarket.name = res.data.name || "";
        if(res.data.online == '1'){
          console.log(" ----------- 在线 ------------- ")
          // 子组件可能尚未挂载，判空避免竞态下抛 TypeError
          this.$refs.realtimeMonitor && this.$refs.realtimeMonitor.startPlay();
        }
        // 解决有时不显示名称问题
        setTimeout(() => {
            uni.$emit("video::setTitle", res.data.name);
        }, 500);
      });
    },
    /**
     * 监听子组件断流事件
     */
    onVoicingControl() {
      // 判断是否喊话中
      if (this.broadcastStatus === this.STATIC_CODE_SHOUTING) {
        // 结束喊话
        this.stopBroadcast();
      }
    },
    /**
     * 通话图标点击喊话事件
     */
    onVoiceControl() {
      if (!this.isEditPermission) {
        toast(STATIC.NO_AUTH_TIP);
        return;
      }
      // #ifdef APP-PLUS
      plus.android.requestPermissions(["android.permission.RECORD_AUDIO"], (e) => {
        if (e.deniedAlways.length > 0) {
          toast("麦克风权限被永久拒绝");
        } else if (e.deniedPresent.length > 0) {
          toast("麦克风权限被临时拒绝");
        } else if (e.granted.length > 0) {
          console.log(" ----------- ")
          this.startBroadcast();
        }
      });
      setTimeout(() => {
        uni.$emit("video::playControl");
      }, 500);
      // #endif
      // #ifdef H5
      this.startBroadcast();
      // #endif
    },
    /**
     * 开始语音对讲
     */
    startBroadcast() {
      if (this.broadcastStatus === this.STATIC_CODE_DISCONNECT) {
        // 开始喊话
        this.broadcastStatus = this.STATIC_CODE_CONNECTING;
        const params = {
          id: this.videoId,
          timeout: 30,
          broadcastMode: true,
        };
        startBroadcast(params)
          .then((res) => {
            const url = res.data.rtcs + "&sign=" + res.data.pushKey;
            this.broadcastUrl = url;
          })
          .catch(() => {
            this.broadcastStatus = this.STATIC_CODE_DISCONNECT;
          });
      } else if (this.broadcastStatus === this.STATIC_CODE_SHOUTING) {
        // 结束喊话
        this.stopBroadcast();
      }
    },
    /**
     * 结束语音对讲
     */
    stopBroadcast() {
      // 判断是否喊话中
      if ([this.STATIC_CODE_CONNECTING, this.STATIC_CODE_SHOUTING].includes(this.broadcastStatus)) {
        this.broadcastStatus = this.STATIC_CODE_DISCONNECT;
        this.broadcastUrl = "";
        stopBroadcast({ id: this.videoId }).then(() => {});
      }
    },
    /**
     * 接收render.js回调事件，修改通话状态
     * @param e 信息
     */
    changeBroadcastStatus(e) {
      this.broadcastStatus = e.status;
      if ([this.STATIC_CODE_DISCONNECT, this.STATIC_CODE_RELEASE].includes(this.broadcastStatus)) {
        this.broadcastUrl = "";
      }
      e.message && toast(e.message);
    },
    /**
     * 显示上美团弹窗
     */
    showMeituanPopup() {
      this.meituanVisible = true;
    },
    /**
     * 隐藏上美团弹窗
     */
    hideMeituanPopup() {
      this.meituanVisible = false;
    }, 
    /**
     * 上美团弹窗取消
     */
    handleMeituanCancel() {
      console.log('用户取消了操作');
    },
    /**
     * 上美团弹窗确认
     */
    handleMeituanConfirm() {
      console.log('用户确认了操作');
    },
    /**
     * 美团绑定成功
     */
    handleBindSuccess() {
      this.isMeituanBinded = true;
    },
    /**
     * 美团解绑成功
     */
    handleUnbindSuccess() {
      this.isMeituanBinded = false;
    },
    /**
     * 淘宝绑定成功
     */
    handleTaobaoBindSuccess() {
      this.isTaobaoBinded = true;
    },
    /**
     * 淘宝解绑成功
     */
    handleTaobaoUnbindSuccess() {
      this.isTaobaoBinded = false;
    },

    /**
     * 上市场监管局弹窗打开
     */
    showPushMarketPopup() {
      console.log('showPushMarketPopup' ,);
      this.pushMarketVisible = true;
    },
    /**
     * 确认推送
     */
    confirmPush() {
      this.pushConfirmVisible = false;
      this.pushMarketVisible = true;
    },
    /**
     * 取消推送
     */
    async cancelPush() {
      if (this.dontRemindGroup.includes('checked')) {
        this.reminder = false;
        await updateReminder({
          videoId: this.videoId,
          reminder: this.reminder,
        });
      }
      this.pushConfirmVisible = false;
    },
    showPushTaobaoPopup(){
      this.taobaoVisible = true
    },
  },
};
</script>

<script lang="renderjs" module="broadcast">
import ZLMRTCClient from '@/static/js/ZLMRTCClient';
export default {
  data() {
    return {
      // 对讲实例
      broadcastRtc: null,
      // 喊话断开
      STATIC_DISCONNECT: -1,
      // 喊话连接中
      STATIC_CONNECTING: 0,
      // 喊话中
      STATIC_SHOUTING: 1,
    }
  },
  methods: {
    /**
     * 创建喊话实例
     * @param url 音频链接
     */
    initVoice(url) {
      // 对讲实例创建
      this.broadcastRtc = new window.ZLMRTCClient.Endpoint({
        debug: true, // 是否打印日志
        zlmsdpUrl: url,//流地址
        useCamera: false,
        audioEnable: true,
        videoEnable: false,
        recvOnly: false
      })
      // 监听是否支持webrtc
      this.broadcastRtc.on(window.ZLMRTCClient.Events.WEBRTC_NOT_SUPPORT, () => {
        this.$ownerInstance.callMethod("changeBroadcastStatus", {
          message:"不支持webrtc, 无法进行语音喊话",
          status:this.STATIC_DISCONNECT
        });
      });
      // 监听ICE协商是否出错
      this.broadcastRtc.on(window.ZLMRTCClient.Events.WEBRTC_ICE_CANDIDATE_ERROR, () => {
        this.$ownerInstance.callMethod("changeBroadcastStatus", {
          message:"ICE 协商出错",
          status:this.STATIC_DISCONNECT
        });
      });
      // 监听offer anwser交换失败
      this.broadcastRtc.on(window.ZLMRTCClient.Events.WEBRTC_OFFER_ANWSER_EXCHANGE_FAILED, (e) => {
        this.$ownerInstance.callMethod("changeBroadcastStatus", {
          message:"offer anwser 交换失败",
          status:this.STATIC_DISCONNECT
        });
      });
      // 监听状态变化
      this.broadcastRtc.on(window.ZLMRTCClient.Events.WEBRTC_ON_CONNECTION_STATE_CHANGE, (e) => {
        if (e === "connecting") {
          this.$ownerInstance.callMethod("changeBroadcastStatus", {
            message:"",
            status:this.STATIC_CONNECTING
          });
        } else if (e === "connected") {
          this.$ownerInstance.callMethod("changeBroadcastStatus", {
            message:"",
            status:this.STATIC_SHOUTING
          });
        } else if (e === "disconnected") {
          this.$ownerInstance.callMethod("changeBroadcastStatus", {
            message:"",
            status:this.STATIC_DISCONNECT
          });
        } else if (e === "failed") {
          this.$ownerInstance.callMethod("changeBroadcastStatus", {
            message:"连接失败",
            status:this.STATIC_DISCONNECT
          });
        }
      });
      // 监听失败异常
      this.broadcastRtc.on(window.ZLMRTCClient.Events.CAPTURE_STREAM_FAILED, (e) => {
        let message = "";
        if(typeof e === "undefined"){
          message = "未开启麦克风权限，喊话失败";
        }else{
          message = "捕获流失败";
        }
        this.$ownerInstance.callMethod("changeBroadcastStatus", {
          message:message,
          status:this.STATIC_DISCONNECT
        });
      });
    },
    /**
     * 结束语音对讲
     */
    closeBroadcast() {
      if(this.broadcastRtc){
        this.broadcastRtc.close();
        this.broadcastRtc = null;
      }
    },
    /**
     * 监听音频链接变化
     * @param url 音频链接
     */
    bindChangeBroadcastUrl(url) {
      url && this.initVoice(url);
      !url && this.closeBroadcast();
    }
  },
}
</script>

<style scoped lang="scss">
.monitor-container {
  width: 750rpx;
  height: 100vh;
  background-color: #f5f7f9;
  padding-top: 598rpx;
  box-sizing: border-box;
  position: relative;
  .content {
    width: 100%;
    height:100%;
    overflow-y: auto;
  }
  ::v-deep .u-tabbar {
    &__content__item-wrapper {
      height: 112rpx;
    }
    &-item__text {
      height: 32rpx;
      font-weight: 500;
      font-size: 20rpx;
      line-height: 32rpx;
      margin-top: 0;
    }
    .icon {
      width: 48rpx;
      height: 48rpx;
    }
  }
}
.slot-content {
  padding: 24rpx;
  .confirm-text {
    font-size: 30rpx;
    color: #606266;
    margin-bottom: 30rpx;
    text-align: left;
    line-height: 1.5;
  }
  .confirm-checkbox {
    display: flex;
    justify-content: center;
  }
}
</style>
