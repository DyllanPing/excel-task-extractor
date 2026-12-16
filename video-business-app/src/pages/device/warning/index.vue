<template>
  <!--AI预警-->
  <view
    class="warning-container"
    :style="{ '--navbar-height': `${navBarHeight}px` }"
  >
    <!--头部导航栏-->
    <vba-navbar text="AI预警" />
    <!--筛选栏-->
    <view class="screen">
      <!--日期选择-->
      <view
        class="screen-date"
        @click="onSelectDate"
      >
        <view class="label">
          {{ date ? date : "日期" }}
        </view>
        <image
          src="/static/images/device/warning/icon_arrow_tip.png"
          class="icon"
          :style="{ transform: showCalendar ? 'rotate(180deg)' : 'rotate(0)' }"
        />
      </view>
      <!--算法选择-->
      <view
        class="screen-algorithm"
        @click="onSelectAlgorithm"
      >
        <view class="label">
          {{ algorithmName ? algorithmName : "算法类型" }}
        </view>
        <image
          src="/static/images/device/warning/icon_arrow_tip.png"
          class="icon"
          :style="{ transform: showAlgorithmPicker ? 'rotate(180deg)' : 'rotate(0)' }"
        />
      </view>
    </view>
    <!--预警列表-->
    <u-list
      class="list"
      v-if="warningList.length > 0"
      @scrolltolower="onScrollToLower"
    >
      <u-list-item
        v-for="(item, index) in warningList"
        :key="item.id || index"
      >
        <uni-swipe-action>
          <uni-swipe-action-item>
            <view
              class="list-item"
              :class="{ 'list-item--first': index === 0 }"
            >
              <!--告警截图-->
              <image
                :src="item.imageUrl"
                class="picture"
                mode="aspectFill"
                @click="onPreviewImage(item.imageUrl)"
              />
              <!--信息-->
              <view class="info">
                <!--告警描述-->
                <view class="info-title">
                  {{ getWarningTitle(item) }}
                </view>
                <!--算法名称-->
                <view
                  class="info-algorithm"
                  :style="{ color: getAlgorithmColor(item.algorithmId, item.algorithmName) }"
                >
                  {{ getAlgorithmShortName(item) }}
                </view>
              </view>
              <!--时间轴-->
              <view class="timeline">
                <view class="timeline-info">
                  <text class="timeline-time">{{ getAlarmTimeText(item.alarmTime) }}</text>
                  <text
                    class="timeline-date"
                    v-if="!date"
                  >{{ getAlarmDateText(item.alarmTime) }}</text>
                </view>
                <view
                  class="timeline-dot"
                  
                />
              </view>
            </view>
            <template #right>
              <view
                class="list-swipe"
                @click="onFalseAlarm(item, index)"
              >
                <image
                  src="/static/images/device/warning/icon_false_alarm.png"
                  class="icon"
                />
                <view class="text">误报</view>
              </view>
            </template>
          </uni-swipe-action-item>
        </uni-swipe-action>
      </u-list-item>
    </u-list>
    <!--预警为空-->
    <view
      class="empty"
      v-else
    >
      <image
        src="/static/images/device/warning/icon_empty.png"
        class="empty-icon"
      />
      <text class="empty-label">暂无预警消息</text>
    </view>
    <!--日历-->
    <comp-calendar
      ref="calendar"
      :date="date"
      @confirm="onConfirmDate"
      @changePopup="onControlPopup"
    />
    <!--算法类型选择器-->
    <u-picker
      :show="showAlgorithmPicker"
      :columns="algorithmList"
      :defaultIndex="[currentAlgorithmIndex]"
      keyName="algorithmName"
      @cancel="showAlgorithmPicker = false"
      @confirm="onConfirmAlgorithm"
    />
  </view>
</template>

<script>
import CompCalendar from "@/pages/device/monitor/components/comp-calendar/index.vue";
import { formatTime } from "@/utils/common";
import { getAlgorithmColor } from "@/utils/alarm-algorithm-color";
import { getAlgorithmShortName } from "@/utils/alarm-timeline";
import { getAlarmList, getEquipmentAlgorithmList, misreport } from "@/api/device/monitor";
import { toast } from "@/plugins/message";

export default {
  name: "DeviceWarning",
  components: {
    CompCalendar,
  },
  data() {
    return {
      // 预警列表
      warningList: [],
      // 日期
      date: "",
      // 算法名称
      algorithmName: "",
      // 选择算法序号
      currentAlgorithmIndex: 0,
      // 查询表单
      searchForm: {
        equipmentId: "",
        algorithmId: 0,
        pageNum: 1,
        pageSize: 10,
        startTime: "",
        endTime: "",
      },
      // 数据总数
      total: 0,
      // 日历是否显示
      showCalendar: false,
      // 算法类型选择器是否显示
      showAlgorithmPicker: false,
      // 算法列表
      algorithmList: [
        [
          {
            id: 0,
            algorithmName: "全部",
          },
        ],
      ],
    };
  },
  computed: {
    // 导航栏高度
    navBarHeight() {
      return this.$store.state.system.navBarHeight;
    },
  },
  onLoad(option) {
    this.searchForm.equipmentId = option.equipmentId;
    // this.date = formatTime(new Date(), "yyyy-MM-dd");
    // this.searchForm.startTime = this.date + " 00:00:00";
    // this.searchForm.endTime = this.date + " 23:59:59";
    this.searchForm.pageNum = 1;
    this.warningList = [];
    this.getAlarmList();
    this.getEquipmentAlgorithmList();
  },
  onBackPress() {
    const eventChannel = this.getOpenerEventChannel();
    eventChannel.emit("back");
  },
  methods: {
    getAlgorithmColor,
    getAlgorithmShortName,
    /**
     * 获取告警描述
     * @param item 告警信息
     */
    getWarningTitle(item) {
      const content = item.alarmContent || item.alarmDesc || item.description;
      if (content) return content;
      const name = getAlgorithmShortName(item).replace(
        /(识别|检测|监测|预警|监管|防护|统计)$/,
        ""
      );
      return name ? `检测到${name}` : "检测到告警";
    },
    /**
     * 获取告警时间（时:分）
     * @param alarmTime 告警时间
     */
    getAlarmTimeText(alarmTime) {
      if (!alarmTime) return "";
      const time = alarmTime.split(" ")[1] || "";
      return time.split(":").slice(0, 2).join(":");
    },
    /**
     * 获取告警日期（月-日）
     * @param alarmTime 告警时间
     */
    getAlarmDateText(alarmTime) {
      if (!alarmTime) return "";
      return alarmTime.split(" ")[0].split("-").slice(1).join("-");
    },
    /**
     * 选择日期
     */
    onSelectDate() {
      this.$refs.calendar.open();
    },
    /**
     * 日历回调事件
     * @param date 日期
     */
    onConfirmDate(date) {
      this.date = date;
      this.searchForm.startTime = this.date + " 00:00:00";
      this.searchForm.endTime = this.date + " 23:59:59";
      this.searchForm.pageNum = 1;
      this.warningList = [];
      this.getAlarmList();
    },
    /**
     * 日历弹出层显示隐藏回调事件
     * @param val 值
     */
    onControlPopup(val) {
      this.showCalendar = val;
    },
    /**
     * 选择算法类型
     */
    onSelectAlgorithm() {
      this.showAlgorithmPicker = true;
    },
    /**
     * 算法类型选择器回调事件
     * @param val 值
     */
    onConfirmAlgorithm(val) {
      this.algorithmName = val.value[0].algorithmName === "全部" ? "" : val.value[0].algorithmName;
      this.searchForm.algorithmId = val.value[0].id;
      this.currentAlgorithmIndex = val.indexs[0];
      this.showAlgorithmPicker = false;
      this.searchForm.pageNum = 1;
      this.warningList = [];
      this.getAlarmList();
    },
    /**
     * 误报
     * @param info 告警信息
     * @param index 序号
     */
    onFalseAlarm(info, index) {
      misreport(info.id).then((res) => {
        toast(res.data);
        this.warningList.splice(index, 1);
        this.total--;
      });
    },
    /**
     * 获取AI预警列表
     */
    getAlarmList() {
      getAlarmList(this.searchForm).then((res) => {
        this.warningList.push(...res.data.records);
        this.total = res.data.total;
      });
    },
    /**
     * 获取设备下的算法列表
     */
    getEquipmentAlgorithmList() {
      const params = {
        equipmentId: this.searchForm.equipmentId,
      };
      getEquipmentAlgorithmList(params).then((res) => {
        this.algorithmList[0].push(...res.data);
      });
    },
    /**
     * 预览图片
     * @param url 链接
     */
    onPreviewImage(url) {
      uni.previewImage({
        current: 0,
        urls: [url],
      });
    },
    /**
     * 列表滑动到底部
     */
    onScrollToLower() {
      if (this.total > this.warningList.length) {
        this.searchForm.pageNum++;
        this.getAlarmList();
      }
    },
  },
};
</script>

<style scoped lang="scss">
.warning-container {
  width: 750rpx;
  height: 100vh;
  background-color: #f5f7f9;
  .screen {
    width: 100%;
    height: 80rpx;
    background: #ffffff;
    padding: 22rpx 0;
    box-sizing: border-box;
    display: flex;
    align-items: center;
    &-date {
      width: 50%;
      height: 100%;
      display: flex;
      align-items: center;
      justify-content: flex-end;
      padding-right: 48rpx;
      box-sizing: border-box;
      .label {
        height: 36rpx;
        font-weight: 400;
        font-size: 26rpx;
        color: #222222;
        line-height: 36rpx;
      }
      .icon {
        width: 14rpx;
        height: 8rpx;
        margin-left: 8rpx;
      }
    }
    &-algorithm {
      width: 50%;
      height: 100%;
      display: flex;
      align-items: center;
      justify-content: flex-start;
      padding-left: 48rpx;
      box-sizing: border-box;
      .label {
        height: 36rpx;
        font-weight: 400;
        font-size: 26rpx;
        color: #222222;
        line-height: 36rpx;
      }
      .icon {
        width: 14rpx;
        height: 8rpx;
        margin-left: 8rpx;
      }
    }
  }
  .list {
    width: 100%;
    height: calc(100% - 80rpx - var(--status-bar-height) - var(--navbar-height)) !important;
    background-color: #ffffff;
    box-sizing: border-box;
    &-item {
      width: 100%;
      display: flex;
      align-items: center;
      justify-content: flex-start;
      position: relative;
      padding: 20rpx 32rpx;
      box-sizing: border-box;
      // 时间轴竖线
      &::after {
        content: "";
        position: absolute;
        top: 0;
        bottom: 0;
        right: 39rpx;
        width: 2rpx;
        background-color: #ddd;
      }
      &.list-item--first::after {
        top: 40rpx;
      }
      .picture {
        width: 224rpx;
        height: 150rpx;
        border-radius: 8rpx;
        background-color: #f5f7f9;
        flex-shrink: 0;
      }
      .info {
        flex: 1;
        min-width: 0;
        margin: 0 16rpx 0 24rpx;
        .info-title {
          font-weight: 500;
          font-size: 32rpx;
          color: #222222;
          line-height: 44rpx;
          margin-bottom: 12rpx;
          overflow: hidden;
          white-space: nowrap;
          text-overflow: ellipsis;
        }
        .info-algorithm {
          font-weight: 500;
          font-size: 28rpx;
          line-height: 40rpx;
          overflow: hidden;
          white-space: nowrap;
          text-overflow: ellipsis;
        }
      }
      .timeline {
        align-self: stretch;
        flex-shrink: 0;
        display: flex;
        align-items: flex-start;
        padding-top: 6rpx;
        position: relative;
        z-index: 1;
        &-info {
          display: flex;
          flex-direction: column;
          align-items: flex-end;
        }
        &-time {
          font-weight: 400;
          font-size: 26rpx;
          color: rgba(34, 34, 34, 0.4);
          line-height: 36rpx;
        }
        &-date {
          font-weight: 400;
          font-size: 22rpx;
          color: rgba(34, 34, 34, 0.25);
          line-height: 30rpx;
        }
        &-dot {
          width: 14rpx;
          height: 14rpx;
          border-radius: 50%;
          border: 6rpx solid #ffffff;
          box-sizing: content-box;
          margin: 8rpx -6rpx 0 10rpx;
          background-color: #ddd;
        }
      }
    }
    &-swipe {
      width: 112rpx;
      height: 100%;
      background-color: #222222;
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      .icon {
        width: 44rpx;
        height: 44rpx;
        margin-bottom: 6rpx;
      }
      .text {
        height: 34rpx;
        font-weight: 500;
        font-size: 24rpx;
        color: #ffffff;
        line-height: 34rpx;
      }
    }
    ::v-deep .u-list-item {
      background: #ffffff;
      overflow: hidden;
    }
  }
  .empty {
    width: 100%;
    height: calc(100% - 80rpx - var(--status-bar-height) - var(--navbar-height)) !important;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    &-icon {
      width: 468rpx;
      height: 242rpx;
      margin-bottom: 32rpx;
    }
    &-label {
      font-weight: 400;
      font-size: 28rpx;
      color: #a6b0ba;
      line-height: 40rpx;
    }
  }
}
::v-deep .u-picker__view__column__item {
  display: flex !important;
}
</style>
