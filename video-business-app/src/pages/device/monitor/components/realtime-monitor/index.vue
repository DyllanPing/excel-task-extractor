<template>
  <!--实时监控-->
  <view class="realtime-monitor">
    <!--操作栏新-->
    <view class="realtime-monitor-pageselect">
      <view
        v-for="(item, index) in pageselectList"
        :key="index"
        class="item"
        :class="{ 'item--active': activeIndex == index }"
        @click="handlePageSelectClick(item , index)"
      >
        <image :src="item.iconActive" class="icon" v-if="activeIndex == index && item.iconActive " />
        <image :src="item.icon" class="icon" v-else/>
        <text>{{ item.name }}</text>
      </view>
    </view>
    <view class="realtime-monitor-content">
      <!--摄像头控制（镜头翻转、喊话、云台控制）-->
      <template v-if="isShowCameraControl">
        <!--云台控制圆盘容器，镜头翻转和喊话绝对定位在左右上方-->
        <view class="realtime-monitor-ptz">
          <!--镜头翻转 - 左上方-->
          <view class="triangular-btn triangular-btn--left" @click="handleFlipClick">
            <view class="triangular-btn-bg">
              <image
                src="/static/images/device-new/monitor/shout_bg.png"
                class="triangular-btn-img triangular-btn-img--left"
              />
            </view>
            <view class="triangular-btn-content" style="margin-left: -35px;">
              <image
                src="/static/images/device-new/monitor/flip_black.svg"
                class="triangular-btn-icon"
              />
              <text class="triangular-btn-text">镜头翻转</text>
            </view>
          </view>
          <!--喊话 - 右上方-->
          <view class="triangular-btn triangular-btn--right" @click="onVoiceControl">
            <view class="triangular-btn-bg">
              <image
                src="/static/images/device-new/monitor/shout_bg.png"
                class="triangular-btn-img triangular-btn-img--right"
              />
            </view>
            <view class="triangular-btn-content" style="margin-left: 5px;">
              <image
                src="/static/images/device-new/monitor/shout_black.svg"
                class="triangular-btn-icon"
              />
              <text class="triangular-btn-text">喊话</text>
            </view>
          </view>
          <!--云台控制圆盘-->
          <view class="disc">
            <view
              v-for="(item, index) in ['up', 'down', 'left', 'right']"
              :key="index"
              class="icon"
              :class="item"
              @touchstart="onPtzControl(item)"
              @touchend="onPtzControl('stop')"
            >
              <image
                src="/static/images/device/monitor/icon_arrow.png"
                class="icon-common"
              />
            </view>
            <view class="middle" />
            <view class="shadow" />
            <view class="background" />
          </view>
        </view>

        <!--提醒-->
        <view class="realtime-monitor-remind">
          <image
            src="/static/images/device/monitor/icon_remind.png"
            class="icon"
          />
          仅有支持云台控制和语音喊话功能的设备可使用该功能
        </view>
      </template>

      <template v-if="isShowCameraConfig">
        <!--摄像头配置-->
        <comp-camera-config
          v-if="macAddress"
          :video-id="videoId"
          @saved="onCameraConfigSaved"
        />
        <view v-else class="realtime-monitor-camera-config-empty">
          <image
            src="/static/images/device/monitor/icon_remind.png"
            class="icon"
          />
          <text>非扫码接入设备无法配置摄像头</text>
        </view>
      </template>


      <!--  上美团 -->
      <view class="realtime-monitor-smt" v-if="isShowSmt">
        <view class="monitor-item" v-if="meituan">
          <image
            src="/static/images/device/monitor/up_meituan.svg"
            class="monitor-contrl-item"
            @click="handleUpMeituanClick"
          />
          <text class="item-text">{{ isMeituanBinded ? '解绑美团' : '上美团' }}</text>
        </view>
        <view class="monitor-item" v-if="isCanPushMarket">
          <image
            src="/static/images/device/monitor/shijianju.svg"
            class="monitor-contrl-item"
            @click="handlePushMarketClick"
          />
          <text class="item-text">{{ isMarketBinded ? '推送详情' : '推送市监局' }}</text>
        </view>
        <view class="monitor-item" v-if="isCanPushMarket">
          <image
            src="/static/images/device/monitor/taobao.png"
            class="monitor-contrl-item"
            @click="handlePushTaobaoClick"
          />
          <text class="item-text">{{ isTaobaoBinded ? '解绑淘宝' : '上淘宝闪购' }}</text>
        </view>
      </view>

      <!--镜头翻转确认弹窗-->
      <u-modal
        :show="flipConfirmVisible"
        title="提示"
        content="确定要反转镜头吗？"
        showCancelButton
        @confirm="handleConfirmFlip"
        @cancel="flipConfirmVisible = false"
      />
    </view>
  </view>
</template>

<script>
import {
  startPlay,
  ptzControl,
  getRealtimeSnap,
  stopPlay,
  flipVideo,
} from "@/api/device/monitor";
import CompCameraConfig from "@/pages/device/monitor/components/comp-camera-config/index.vue";
import { toast } from "@/plugins/message";
import { formatTime } from "@/utils/common";
import { STATIC } from "@/utils/constant";

export default {
  name: "RealtimeMonitor",
  components: {
    CompCameraConfig,
  },
  props: {
    // 设备id
    videoId: {
      type: [String, Number],
      default: "",
    },
    // 喊话状态
    broadcastStatus: {
      type: [String, Number],
      default: -1,
    },
    // 是否拥有编辑权限
    isEditPermission: {
      type: Boolean,
      default: false,
    },
    // 是否有上美团按钮
    meituan: {
      type: Boolean,
      default: false,
    },
    isCanPushMarket: {
      type: Boolean,
      default: false,
    },
    isMeituanBinded: {
      type: Boolean,
      default: false,
    },
    isMarketBinded: {
      type: Boolean,
      default: false,
    },
    isTaobaoBinded: {
      type: Boolean,
      default: false,
    },
    macAddress: {
      type: String,
      default: "",
    },
  },
  data() {
    return {
      // 是否静音
      isMute: true,
      // 播放链接
      previewUrl: "",
      // 播放链接（flv格式）
      flvPreviewUrl: "",

      // 是否播放
      isPlaying: true,
      // 是否截图
      isShoting: false,
      // 组件与页面切换
      pageselectList: [
        {
          icon:'/static/images/device-new/monitor/monitor.png',
          iconActive:'/static/images/device-new/monitor/monitor_active.svg',
          tag:'realTimeMonitor',
          name: '实时监控'
        },
        {
          icon: "/static/images/device-new/monitor/repaly.png",
          tag: "videoReplay",
          name: "录像回看",
        },
        {
          icon: "/static/images/device-new/monitor/contrl.png",
          iconActive:'/static/images/device-new/monitor/contrl_active.svg',
          tag: "cameraControl",
          name: "摄像头控制",
        },
        {
          icon: "/static/images/device-new/monitor/set.png",
          iconActive:'/static/images/device-new/monitor/config_active.svg',
          tag: "cameraConfig",
          name: "摄像头配置",
        },
        {
          icon: "/static/images/device-new/monitor/aiwarn.png",
          // 无对应高亮图标，激活时仅文字变色
          tag: "aiWarning",
          name: "AI预警",
        },
        {
          icon: "/static/images/device-new/monitor/set.png",
          iconActive:'/static/images/device-new/monitor/ai_setting_active.svg',
          tag: "aiSetting",
          name: "AI设置",
        },
      ],
      // 默认激活 0
      activeIndex: 0,
      // 是否展示摄像头控制区域（镜头翻转、喊话、云台控制）
      isShowCameraControl: false,
      // 是否展示摄像头配置
      isShowCameraConfig: false,
      // 是否展示上美团等
      isShowSmt: true,
      // 镜头翻转确认弹窗
      flipConfirmVisible: false,
      flipConfirmLoading: false,
      // subNVue 是否已就绪（已注册 video::changeUrl 监听）
      videoReady: false,
      // subNVue 未就绪时缓存的视频链接，待 ready 后补发
      pendingUrl: "",
    };
  },
  beforeCreate() {
    // 喊话断开
    this.STATIC_CODE_DISCONNECT = -1;
    // 喊话连接中
    this.STATIC_CODE_CONNECTING = 0;
    // 喊话中
    this.STATIC_CODE_SHOUTING = 1;
    // 释放资源
    this.STATIC_CODE_RELEASE = -2;
  },
  mounted() {
    console.log("real time  ---------- mounte")
    // 视频点播
     // 调动至父组件调用 去掉了 1000 延迟，父组件中调用startPlay方法防止竞态发生;
    // this.startPlay();  
    // 监听声音控制回调
    uni.$on("muteControlCallback", (val) => {
      this.isMute = val;
    });
    // 监听截图控制
    uni.$on("realtimeShot", () => {
      this.onGetRealtimeSnap();
    });
    // 监听喊话控制
    uni.$on("voiceControl", () => {
      this.onVoiceControl();
    });
    // 监听 subNVue 就绪通知：注册完 video::changeUrl 监听后才会触发
    uni.$on("video::ready", this.onVideoReady);
  },
  beforeDestroy() {
    uni.$off("muteControlCallback");
    uni.$off("realtimeShot");
    uni.$off("voiceControl");
    uni.$off("video::ready", this.onVideoReady);
  },
  methods: {

    /**
     * 声音控制
     */
    onMuteControl() {
      uni.$emit("muteControl");
    },
    /**
     * 点播
     */
    startPlay() {
      startPlay({ id: this.videoId })
        .then((res) => {
          console.log(" startPlay   开始响应 --------------- ", res);
          const url = res && res.data && res.data.fmp4;
          if (!url) {
            toast("获取播放链接失败");
            return;
          }
          this.previewUrl = url;
          this.flvPreviewUrl = res.data.flv;
          this.isPlaying = true;
          // subNVue 已就绪则立即下发；否则缓存，待 video::ready 后补发
          if (this.videoReady) {
            uni.$emit("video::changeUrl", this.previewUrl);
          } else {
            this.pendingUrl = this.previewUrl;
          }
        })
        .catch((err) => {
          console.log("startPlay 接口异常", err);
          toast("视频加载失败，请重试");
        });
    },
    /**
     * subNVue 就绪回调：若已有缓存链接则补发 changeUrl
     */
    onVideoReady() {
      this.videoReady = true;
      if (this.pendingUrl) {
        const url = this.pendingUrl;
        this.pendingUrl = "";
        uni.$emit("video::changeUrl", url);
      }
    },
    /**
     * 云台控制
     * @param action 动作
     */
    onPtzControl(action) {
      if (!this.isEditPermission) {
        action !== "stop" && toast(STATIC.NO_AUTH_TIP);
        return;
      }
      uni.$emit("ptzControl", action !== "stop");
      const option = {
        id: this.videoId,
        command: action,
        horizonSpeed: 90,
        verticalSpeed: 90,
        zoomSpeed: 90,
      };
      ptzControl(option).then(() => {});
    },
    /**
     * 实时监控截图
     */
    onGetRealtimeSnap() {
      // #ifdef APP-PLUS
      plus.android.requestPermissions(["android.permission.CAMERA"], (e) => {
        if (e.deniedAlways.length > 0) {
          toast("相册权限被永久拒绝");
        } else if (e.deniedPresent.length > 0) {
          toast("相册权限被临时拒绝");
        } else if (e.granted.length > 0) {
          this.getRealtimeSnap();
        }
      });
      this.playControl();
      // #endif
    },
    /**
     * 实况截图
     */
    getRealtimeSnap() {
      const params = {
        id: this.videoId,
        playUrl: this.flvPreviewUrl,
      };
      getRealtimeSnap(params)
        .then((res) => {
          const bitmap = new plus.nativeObj.Bitmap("realtime");
          bitmap.loadBase64Data(
            "data:image/jpg;base64," + res.data,
            () => {
              const url = "_doc/" + formatTime(new Date()) + ".png";
              bitmap.save(
                url,
                {
                  overwrite: true,
                },
                () => {
                  uni.saveImageToPhotosAlbum({
                    filePath: url,
                    success: () => {
                      toast("截图成功，已保存到相册");
                      bitmap.clear();
                    },
                  });
                  this.playControl();
                },
                () => {
                  toast("截图失败");
                  bitmap.clear();
                }
              );
            },
            () => {
              toast("截图失败");
              bitmap.clear();
            }
          );
        })
        .catch((e) => {
          console.log("截图时出错");
          console.log(e);
        });
    },
    /**
     * 通话图标点击喊话事件
     */
    onVoiceControl() {
      this.$emit("voiceControl");
    },

    /**
     * 相册授权时继续播放视频
     */
    playControl() {
      setTimeout(() => {
        console.log('realtime-monitor/index, playControl', this.$refs.realtimeMonitor)
        uni.$emit("video::playControl");
      }, 500);
    },
    handleUpMeituanClick() {
      uni.$emit("openUpMeituan");
    },
    handlePushMarketClick() {
      uni.$emit("openPushMarket");
    },
    handlePushTaobaoClick(){
      uni.$emit("openPushTaobao");
    },
    /**
     * 镜头翻转点击
     */
    handleFlipClick() {
      if (!this.isEditPermission) {
        toast(STATIC.NO_AUTH_TIP);
        return;
      }
      if (this.flipConfirmLoading || !this.videoId) return;
      this.flipConfirmVisible = true;
    },
    /**
     * 确认镜头翻转
     */
    handleConfirmFlip() {
      this.flipConfirmVisible = false;
      if (this.flipConfirmLoading || !this.videoId) return;
      this.flipConfirmLoading = true;
      flipVideo({ id: this.videoId })
        .then((res) => {
          toast(res.data || "摄像头翻转中，请稍等...");
        })
        .catch(() => {})
        .finally(() => {
          this.flipConfirmLoading = false;
        });
    },
    /**
     * 跳转或改变组件
     * @param item 选择的项
     */
    handlePageSelectClick(item, index) {
      this.activeIndex = index
      this.isShowCameraControl = false
      this.isShowCameraConfig = false
      this.isShowSmt = false
      switch (item.tag) {
        case "realTimeMonitor":
          // 实时监控 - 显示上美团等入口
          this.isShowSmt = true
          break;
        case "videoReplay":
          this.$emit("changeTab", 1);
          break;
        case "cameraControl": // 展示摄像头控制（镜头翻转、喊话、云台控制）
          this.isShowCameraControl = true
          break;
        case "cameraConfig": // 展示摄像头配置
          this.isShowCameraConfig = true
          break;
        case "aiWarning": // AI预警
          this.$emit("changeTab", 2);
          break;
        case "aiSetting": // AI设置
          this.$emit("changeTab", 3);
          break;
      }
    },
    /**
     * 摄像头配置保存成功后收起配置区，回到实时监控
     * 暂不跳转，保留逻辑便于后续恢复
     */
    onCameraConfigSaved() {
      // this.isShowCameraConfig = false;
      // this.isShowCameraControl = false;
      // this.isShowSmt = true;
      // this.activeIndex = 0;
    },
  },
};
</script>

<style scoped lang="scss">
.realtime-monitor {
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
  &-content {
    flex: 1;
    /* 允许内容超出时自身滚动，而不是撑开父容器 */
    min-height: 0;
    overflow: auto;
  }
  &-pageselect {
    display: flex;
    align-items: center;
    justify-content: space-around;
    height: 140rpx;
    flex-shrink: 0;
    box-shadow: 0 4rpx 8rpx 0 rgba(0, 0, 0, 0.08);
    padding: 20rpx 16rpx;
    .item {
      display: flex;
      align-items: center;
      flex-direction: column;
      width: 100rpx;
      font-weight: 500;
      font-size: 10px;
      color: #222222;
      letter-spacing: 0;
      text-align: center;
      transition: color 0.2s ease;
      .icon {
        width: 48rpx;
        height: 48rpx;
      }
      &--active {
        color: #436FFF;
        text {
          color: #436FFF;
        }
      }
    }
  }

  .triangular-btn {
    position: absolute;
    z-index: 20;
    cursor: pointer;

    &-bg {
      position: absolute;
      top: 0;
      left: 0;
      width: 100%;
      height: 100%;
    }

    &-img {
      width: 100%;
      height: 100%;
      display: block;

      &--left {
        transform: scaleX(-1);
      }

      &--right {
        /* 保持原样 */
      }
    }

    &-content {
      position: relative;
      z-index: 1;
      display: flex;
      flex-direction: column;
      align-items: center;
      width: 100%;
      height: 100%;
      box-sizing: border-box;
      transition: opacity 0.2s ease;
      &:active {
        opacity: 0.75;
      }
    }

    &--left &-content {
      justify-content: flex-end;
      padding: 0 20rpx 40rpx;
      transform: translateX(-40rpx);
    }

    /* 镜头翻转与喊话镜像布局：图标文字靠左，抵消右侧按钮的 margin-left 偏移 */
    &--left &-icon,
    &--left &-text {
      margin-left: 0;
      margin-right: 30px;
    }

    &--right &-content {
      justify-content: flex-end;
      padding: 0 20rpx 40rpx;
      transform: translateX(40rpx);
    }

    &-icon {
      width: 48rpx;
      height: 48rpx;
      margin-left: 30px;
      margin-top: 10px;
      color: #999;
    }

    &-text {
      font-size: 20rpx;
      color: #222222;
      font-weight: 600;
      margin-top: 6rpx;
            margin-left: 30px;      color: #999;
      
    }

    &--left {
      top: 40rpx;
      left: 50%;
      transform: translateX(-300rpx);
      width: 200rpx;
      height: 170rpx;
    }

    &--right {
      top: 40rpx;
      right: 50%;
      transform: translateX(300rpx);
      width: 200rpx;
      height: 170rpx;
    }
  }

  &-ptz {
    width: 100%;
    display: flex;
    align-items: center;
    justify-content: center;
    position: relative;
    padding: 120rpx 32rpx 32rpx;
    .disc {
      width: 460rpx;
      height: 460rpx;
      background-color: rgba(176, 181, 192, 0.15);
      padding: 8rpx;
      box-sizing: border-box;
      border-radius: 50%;
      position: relative;
      .icon {
        width: 48rpx;
        height: 48rpx;
        position: absolute;
        z-index: 10;
        display: flex;
        align-items: center;
        justify-content: center;
        &-common {
          width: 24rpx;
          height: 12rpx;
        }
      }
      .up {
        top: 38rpx;
        left: 50%;
        transform: translateX(-50%);
        &:active ~ .shadow {
          opacity: 1;
        }
      }
      .down {
        bottom: 38rpx;
        left: 50%;
        transform: translateX(-50%) rotate(180deg);
        &:active ~ .shadow {
          opacity: 1;
          transform: rotate(180deg);
        }
      }
      .right {
        right: 38rpx;
        top: 50%;
        transform: translateY(-50%) rotate(90deg);
        &:active ~ .shadow {
          opacity: 1;
          transform: rotate(90deg);
        }
      }
      .left {
        left: 38rpx;
        top: 50%;
        transform: translateY(-50%) rotate(-90deg);
        &:active ~ .shadow {
          opacity: 1;
          transform: rotate(-90deg);
        }
      }
      .middle {
        width: 128rpx;
        height: 128rpx;
        background-image: linear-gradient(180deg, #ffffff 0%, #f9fafc 100%);
        border: 1rpx solid rgba(151, 151, 151, 0.28);
        border-radius: 50%;
        position: absolute;
        left: 50%;
        top: 50%;
        transform: translate(-50%, -50%);
        z-index: 10;
      }
      .shadow {
        width: 460rpx;
        height: 460rpx;
        opacity: 0;
        background-image: url("@/static/images/device/monitor/icon_shadow.png");
        background-size: 100% 100%;
        position: absolute;
        top: 0;
        left: 0;
        z-index: 5;
      }
      .background {
        width: 100%;
        height: 100%;
        background-color: #ffffff;
        border-radius: 50%;
        position: relative;
        z-index: 8;
      }
    }
  }
  &-smt{
    width: 100%;
    display: flex;
    position: relative;
    padding: 32rpx;
    gap: 48rpx;
    .monitor-item {
      display: flex;
      flex-direction: column;
      align-items: center;
    }
    .monitor-contrl-item {
      width: 40px;
      height: 40px;
    }
    .item-text {
      margin-top: 8rpx;
      font-size: 20rpx;
      color: #222222;
      text-align: center;
      font-weight: 500;
    }
  }
  &-camera-config-empty {
    width: 100%;
    display: flex;
    align-items: center;
    justify-content: center;
    font-weight: 400;
    font-size: 24rpx;
    color: rgba(34, 34, 34, 0.4);
    padding: 120rpx 32rpx;
    .icon {
      width: 28rpx;
      height: 28rpx;
      margin-right: 8rpx;
    }
  }
  &-remind {
    width: 100%;
    height: 34rpx;
    display: flex;
    align-items: center;
    justify-content: center;
    font-weight: 400;
    font-size: 24rpx;
    color: rgba(34, 34, 34, 0.4);
    padding-bottom: 24rpx;
    .icon {
      width: 28rpx;
      height: 28rpx;
      margin-right: 8rpx;
    }
  }
}
</style>