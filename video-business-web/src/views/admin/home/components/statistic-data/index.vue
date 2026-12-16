<!--
 - @author changzhu
 - @time 2024/8/27
 - @description 首页图片、设备数目
-->
<template>
  <div class="statistic-data">
    <!--    首页图片   -->
    <div class="user">
      <img
        src="favicon.ico"
        alt="logo"
        class="logo"
      />
      <div class="user-text">
        <div class="title">Welcome!</div>
        <div class="sub-title">欢迎来到，{{ systemTitle }}!</div>
      </div>
    </div>
    <!-- 设备量信息  -->
    <div class="device">
      <div class="device-data">
        <img
          class="device-data-icon"
          src="@/assets/images/admin/home/device_amount_icon.png"
          alt="总设备量"
        />
        <div class="device-data-info">
          <div>总设备量</div>
          <comp-count-to
            :count="deviceNum.count"
            class="total-num"
          />
        </div>
      </div>
      <!--    设备在线率   -->
      <div class="device-rate">
        <img
          class="device-rate-icon"
          src="@/assets/images/admin/home/device_icon.png"
          alt="资源包量"
        />
        <div class="device-rate-info">
          <comp-count-to
            :count="deviceNum.onlineCount"
            class="device-num"
          />
          <div>设备在线量</div>
        </div>
        <div class="device-rate-info">
          <comp-count-to
            :count="deviceNum.offlineCount"
            class="device-num"
          />
          <div>设备离线量</div>
        </div>
        <div class="device-rate-online">
          <comp-count-to
            :count="deviceNum.onRate * 100"
            class="device-num"
          />
          在线率
        </div>
        <!-- 颜色渐变进度条 -->
        <div class="device-rate-progress">
          <el-progress
            type="circle"
            :percentage="deviceNum.onRate * 100"
            :show-text="false"
            :stroke-width="10"
            stroke-linecap="square"
          />
          <!-- 定义修改svg -->
          <svg
            width="0%"
            height="0%"
          >
            <defs>
              <linearGradient
                id="gradient"
                x1="1"
                y1="0"
                x2="0"
                y2="0"
              >
                <stop
                  offset="0%"
                  style="stop-color: #2ebabb"
                />
                <stop
                  offset="100%"
                  style="stop-color: #b7f7e1"
                />
              </linearGradient>
            </defs>
          </svg>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import { deviceInfo } from "@/api/admin/home";
import CompCountTo from "@/views/admin/home/components/comp-count-to/index.vue";
export default {
  name: "StatisticData",
  components: {
    CompCountTo,
  },
  data() {
    return {
      // 设备信息
      deviceNum: {
        // 总设备量
        count: 0,
        // 设备在线量
        onlineCount: 0,
        // 设备离线量
        offlineCount: 0,
        // 在线率
        onRate: 0,
      },
    };
  },
  computed: {
    // 获取标题
    systemTitle() {
      return process.env.VUE_APP_TITLE;
    },
  },
  created() {
    this.getDeviceInfo();
  },
  methods: {
    /**
     * 获取设备数目
     */
    getDeviceInfo() {
      deviceInfo().then((res) => {
        this.deviceNum = res.data;
      });
    },
  },
};
</script>

<style scoped lang="scss">
.statistic-data {
  height: 100%;
  width: 100%;
  display: flex;
  justify-content: space-between;
  .user {
    height: 100%;
    width: 1022px;
    background-image: url("~@/assets/images/admin/home/header_background.png");
    background-size: 100% 100%;
    display: flex;
    align-items: center;
    .logo {
      margin-left: 56px;
      width: 48px;
      height: 48px;
    }
    .user-text {
      margin-left: 32px;
      .title {
        font-weight: 400;
        font-size: 18px;
        color: #9640ec;
        // 渐变颜色
        background-image: linear-gradient(to right, #1665bb 20%, #6b42fb 25%);
        background-clip: text;
        -webkit-background-clip: text;
        -webkit-text-fill-color: transparent;
      }
      .sub-title {
        font-weight: 400;
        font-size: 24px;
        color: #9640ec;
        // 渐变颜色
        background-image: linear-gradient(
          to right,
          #00c0f5 5%,
          #289ef3 20%,
          #5b85f2 40%,
          #9b50ee 80%
        );
        background-clip: text;
        -webkit-background-clip: text;
        -webkit-text-fill-color: transparent;
      }
    }
  }
  .device {
    height: 100%;
    width: 834px;
    display: flex;
    align-items: center;
    padding: 0 48px;
    background-image: url("~@/assets/images/admin/home/amount_green_background.png");
    background-size: 100% 100%;
    &-data {
      display: flex;
      align-items: center;
      margin-right: 70px;
      &-icon {
        margin-right: 4px;
        width: 84px;
        height: 84px;
      }
      &-info {
        font-weight: 400;
        font-size: 16px;
        color: #000000a6;
        .total-num {
          font-family: DINAlternate-Bold;
          font-weight: 700;
          font-size: 24px;
          color: #188eb9;
          margin-top: 8px;
        }
      }
    }
    &-rate {
      height: 100px;
      width: 490px;
      background-image: url("~@/assets/images/admin/home/online_rate_background.png");
      background-size: 100% 100%;
      display: flex;
      align-items: center;
      padding-right: 160px;
      justify-content: space-around;
      position: relative;
      &-icon {
        width: 40px;
        height: 40px;
      }
      &-info {
        font-weight: 400;
        font-size: 14px;
        color: #000000a6;
        .device-num {
          font-family: PingFangSC-SNaNpxibold;
          font-weight: 600;
          font-size: 22px;
          color: #000000d9;
          margin-left: 3px;
        }
      }
      &-online {
        position: absolute;
        display: flex;
        flex-direction: column;
        align-items: center;
        left: 378px;
        font-weight: 400;
        font-size: 14px;
        color: #000000a6;
        .device-num {
          font-family: DINAlternate-Bold;
          font-weight: 700;
          font-size: 24px;
          color: #18a9b9;
        }
      }
      &-progress {
        position: absolute;
        top: -52px;
        left: 352px;
        ::v-deep .el-progress-circle {
          height: 95px !important;
          width: 95px !important;
          transform: scaleX(-1);
        }
        ::v-deep svg > path:nth-child(1) {
          stroke: rgba(241, 243, 244, 0);
        }
        ::v-deep svg > path:nth-child(2) {
          stroke: url(#gradient);
        }
      }
    }
  }
}
</style>
