<!--
 - @author pany
 - @time 2024/8/16
 - @description 视频监控-操作区
-->
<template>
  <div class="monitor-operation">
    <!---语音喊话区-->
    <div class="monitor-operation-voice">
      <div class="voice-top">
        <div class="voice-top-title">语音喊话</div>
        <el-tooltip
          effect="dark"
          placement="top-start"
        >
          <div slot="content">
            支持语音喊话功能的设备，可
            <br />
            使用实时喊话功能进行喊话
          </div>
          <img
            class="voice-top-icon"
            :src="require('@/assets/images/monitor/voice_mind.png')"
          />
        </el-tooltip>
      </div>
      <div class="voice-middle">
        <div class="voice-middle-bg">
          <img
            v-if="isSpeaking"
            class="status-connected"
            :src="statusIcon"
          />
          <img
            class="status-connecting"
            :src="voiceIcon"
          />
        </div>
        <div class="voice-middle-status">{{ broadcastDescribe }}</div>
        <div class="voice-middle-btn">
          <el-button
            type="primary"
            size="mini"
            @click="onStartSpeaker"
            :disabled="isSpeaking"
          >
            喊话
          </el-button>
          <el-button
            size="mini"
            @click="onStopSpeaker"
            :disabled="!isSpeaking"
          >
            停止
          </el-button>
        </div>
      </div>
      <div class="voice-bottom">
        <img
          class="voice-bottom-icon"
          :src="require('@/assets/images/monitor/voice_tip.png')"
        />
        <div class="voice-bottom-title">点击开始喊话</div>
      </div>
    </div>
    <!---分割线-->
    <div class="monitor-operation-line" />
    <!---云台控制区-->
    <div class="monitor-operation-handle">
      <div class="handle-top">
        <div class="handle-top-title">云台控制</div>
        <el-tooltip
          effect="dark"
          placement="top-start"
        >
          <div slot="content">
            支持云台控制功能的设备，可
            <br />
            使用云台控制调整摄像头角度
          </div>
          <img
            class="handle-top-icon"
            :src="require('@/assets/images/monitor/voice_mind.png')"
          />
        </el-tooltip>
      </div>
      <div class="handle-middle">
        <div class="handle-middle-bg">
          <div
            class="up-btn"
            @mouseup="onClickStop"
            @mousedown="onClickUp"
          />
          <div
            class="right-btn"
            @mouseup="onClickStop"
            @mousedown="onClickRight"
          />
          <div
            class="down-btn"
            @mouseup="onClickStop"
            @mousedown="onClickDown"
          />
          <div
            class="left-btn"
            @mouseup="onClickStop"
            @mousedown="onClickLeft"
          />
        </div>
      </div>
      <div class="handle-bottom">
        <img
          class="handle-bottom-icon"
          :src="require('@/assets/images/monitor/voice_tip.png')"
        />
        <div class="handle-bottom-title">点击按钮进行云台控制</div>
      </div>
    </div>
  </div>
</template>

<script>
import { getCloudControl, startBroadcast, stopBroadcast } from "@/api/user/monitor";
import { STATIC } from "@/utils/constant";

export default {
  name: "MonitorOperation",
  props: {
    //设备id
    deviceId: {
      type: String,
      default: "",
    },
    // 是否拥有编辑权限
    isEditPermission: {
      type: Boolean,
      default: false,
    },
  },
  data() {
    return {
      // 语音喊话状态
      isSpeaking: false,
      //喊话状态
      broadcastDescribe: "",
      //通话状态
      broadcastStatus: -1,
      //喊话状态图
      voiceIcon: require("@/assets/images/monitor/voice_mic.png"),
      statusIcon: require("@/assets/images/monitor/speaking.gif"),
      //对讲实例
      broadcastRtc: null,
    };
  },
  watch: {
    broadcastStatus: {
      handler(newVal) {
        switch (newVal) {
          case -1:
            this.broadcastDescribe = "";
            this.voiceIcon = require("@/assets/images/monitor/voice_mic.png");
            this.isSpeaking = false;
            break;
          case 0:
            this.broadcastDescribe = "正在接通中...";
            this.voiceIcon = require("@/assets/images/monitor/connecting.gif");
            this.isSpeaking = true;
            break;
          case 1:
            this.broadcastDescribe = "正在喊话中...";
            this.voiceIcon = require("@/assets/images/monitor/voice_mic_on.png");
            this.isSpeaking = true;
            break;
        }
      },
    },
  },
  beforeDestroy() {
    this.onStopSpeaker();
  },
  methods: {
    /**
     * 开始喊话
     */
    onStartSpeaker() {
      if (!this.isEditPermission) {
        this.$message.error(STATIC.NO_AUTH_TIP);
        return;
      }
      this.broadcastStatus = 0;
      let params = {
        id: this.deviceId,
        timeout: 30,
        broadcastMode: true,
      };
      startBroadcast(params)
        .then((res) => {
          const streamInfo = res.data;
          this.startBroadcast(streamInfo.rtcs, streamInfo.pushKey);
        })
        .catch(() => {
          this.broadcastStatus = -1;
        });
    },
    /**
     * 开始语音喊话
     * @param url 链接
     * @param pushKey 推流鉴权Key
     */
    startBroadcast(url, pushKey) {
      let streamUrl = url + "&sign=" + pushKey;
      //对讲实例创建
      this.broadcastRtc = new window.ZLMRTCClient.Endpoint({
        debug: true, // 是否打印日志
        zlmsdpUrl: streamUrl, //流地址
        simulecast: false,
        useCamera: false,
        audioEnable: true,
        videoEnable: false,
        recvOnly: false,
      });
      //监听是否支持webrtc
      this.broadcastRtc.on(window.ZLMRTCClient.Events.WEBRTC_NOT_SUPPORT, () => {
        this.$message.error("不支持webrtc, 无法进行语音喊话");
        this.broadcastStatus = -1;
      });
      //监听ICE协商是否出错
      this.broadcastRtc.on(window.ZLMRTCClient.Events.WEBRTC_ICE_CANDIDATE_ERROR, () => {
        this.$message.error("ICE 协商出错");
        this.broadcastStatus = -1;
      });
      //监听offer anwser交换失败
      this.broadcastRtc.on(window.ZLMRTCClient.Events.WEBRTC_OFFER_ANWSER_EXCHANGE_FAILED, (e) => {
        this.$message.error("offer anwser 交换失败" + e);
        this.broadcastStatus = -1;
      });
      //监听状态变化
      this.broadcastRtc.on(window.ZLMRTCClient.Events.WEBRTC_ON_CONNECTION_STATE_CHANGE, (e) => {
        if (e === "connecting") {
          this.broadcastStatus = 0;
        } else if (e === "connected") {
          this.broadcastStatus = 1;
        } else {
          this.broadcastStatus = -1;
        }
      });
      //监听失败异常
      this.broadcastRtc.on(window.ZLMRTCClient.Events.CAPTURE_STREAM_FAILED, (e) => {
        if (typeof e === "undefined") {
          this.$message.error("浏览器未给麦克风权限，喊话失败");
        } else {
          this.$message.error("捕获流失败" + e);
        }
        this.broadcastStatus = -1;
      });
    },
    /**
     * 停止喊话
     */
    onStopSpeaker() {
      if (this.broadcastRtc) {
        this.broadcastRtc.close();
        this.broadcastStatus = -1;
        stopBroadcast(this.deviceId).then(() => {});
      }
    },
    /**
     * 云台控制
     */
    onClickControl(command) {
      if (!this.isEditPermission) {
        command !== "stop" && this.$message.error(STATIC.NO_AUTH_TIP);
        return;
      }
      let params = {
        id: this.deviceId,
        command: command,
      };
      getCloudControl(params).then(() => {});
    },
    /**
     * 上
     */
    onClickUp() {
      this.onClickControl("up");
    },
    /**
     * 右
     */
    onClickRight() {
      this.onClickControl("right");
    },
    /**
     * 下
     */
    onClickDown() {
      this.onClickControl("down");
    },
    /**
     * 左
     */
    onClickLeft() {
      this.onClickControl("left");
    },
    /**
     * 停止
     */
    onClickStop() {
      this.onClickControl("stop");
    },
  },
};
</script>

<style scoped lang="scss">
.monitor-operation {
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
  &-voice,
  &-handle {
    flex: 1;
    min-height: 0;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    padding: 8px 12px;
  }
  &-voice {
    .voice-top {
      display: flex;
      align-items: center;
      justify-content: center;
      margin-bottom: 16px;
      &-title {
        font-weight: 500;
        font-size: 16px;
        color: #1d2129;
        margin-right: 6px;
      }
      &-icon {
        width: 16px;
        height: 16px;
      }
    }
    .voice-middle {
      display: flex;
      flex-direction: column;
      align-items: center;
      &-bg {
        width: 160px;
        height: 160px;
        background-image: url("~@/assets/images/monitor/voice_bg.png");
        background-size: cover;
        background-repeat: no-repeat;
        background-position: center;
        display: flex;
        align-items: center;
        justify-content: center;
        position: relative;
        .status-connecting {
          width: 40px;
          height: 40px;
          position: absolute;
          z-index: 2;
        }
        .status-connected {
          width: 112px;
          height: 40px;
          position: absolute;
          z-index: 1;
        }
      }
      &-status {
        display: flex;
        align-items: center;
        justify-content: center;
        min-height: 28px;
        margin-top: 8px;
        font-weight: 400;
        font-size: 14px;
        color: #1d2129;
      }
      &-btn {
        display: flex;
        justify-content: space-between;
        width: 160px;
        margin-top: 8px;
        ::v-deep .el-button {
          border-radius: 8px;
        }
      }
    }
    .voice-bottom {
      display: flex;
      align-items: center;
      justify-content: center;
      margin-top: 16px;
      &-icon {
        width: 16px;
        height: 16px;
      }
      &-title {
        font-weight: 400;
        font-size: 12px;
        color: #86909c;
        margin-left: 4px;
      }
    }
  }
  &-handle {
    .handle-top {
      display: flex;
      align-items: center;
      justify-content: center;
      margin-bottom: 16px;
      &-title {
        font-weight: 500;
        font-size: 16px;
        color: #1d2129;
        margin-right: 6px;
      }
      &-icon {
        width: 16px;
        height: 16px;
      }
    }
    .handle-middle {
      display: flex;
      align-items: center;
      justify-content: center;
      &-bg {
        width: 160px;
        height: 160px;
        background-image: url("~@/assets/images/monitor/operation_bg.png");
        background-size: cover;
        background-repeat: no-repeat;
        background-position: center;
        display: flex;
        position: relative;
        .btn {
          width: 30px;
          height: 30px;
          position: absolute;
          border: none;
          background: transparent;
          background-size: cover;
          background-repeat: no-repeat;
          background-position: center;
          margin: 0;
          cursor: pointer;
        }
        .up-btn {
          @extend .btn;
          top: 2px;
          left: 64px;
          background-image: url("~@/assets/images/monitor/btn_left.png");
          transform: rotate(-90deg);
        }
        .up-btn:hover {
          background-image: url("~@/assets/images/monitor/btn_left_hover.png");
        }
        .up-btn:active {
          background-image: url("~@/assets/images/monitor/btn_left_click.png");
        }
        .right-btn {
          @extend .btn;
          top: 64px;
          right: 2px;
          background-image: url("~@/assets/images/monitor/btn_left.png");
        }
        .right-btn:hover {
          background-image: url("~@/assets/images/monitor/btn_left_hover.png");
        }
        .right-btn:active {
          background-image: url("~@/assets/images/monitor/btn_left_click.png");
        }
        .down-btn {
          @extend .btn;
          bottom: 2px;
          left: 64px;
          background-image: url("~@/assets/images/monitor/btn_left.png");
          transform: rotate(90deg);
        }
        .down-btn:hover {
          background-image: url("~@/assets/images/monitor/btn_left_hover.png");
        }
        .down-btn:active {
          background-image: url("~@/assets/images/monitor/btn_left_click.png");
        }
        .left-btn {
          @extend .btn;
          top: 64px;
          left: 2px;
          background-image: url("~@/assets/images/monitor/btn_left.png");
          transform: rotate(180deg);
        }
        .left-btn:hover {
          background-image: url("~@/assets/images/monitor/btn_left_hover.png");
        }
        .left-btn:active {
          background-image: url("~@/assets/images/monitor/btn_left_click.png");
        }
      }
    }
    .handle-bottom {
      display: flex;
      align-items: center;
      justify-content: center;
      margin-top: 16px;
      &-icon {
        width: 16px;
        height: 16px;
      }
      &-title {
        font-weight: 400;
        font-size: 12px;
        color: #86909c;
        margin-left: 4px;
      }
    }
  }
  &-line {
    margin: 0 20px;
    height: 1px;
    background: #f0f0f0;
    flex-shrink: 0;
  }
}
</style>
