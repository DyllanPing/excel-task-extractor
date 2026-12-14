<template>
  <!--时间配置-->
  <view class="time-configuration">
    <!--提示-->
    <view
      class="remind"
      style="color: rgba(34, 34, 34, 0.7)"
    >
      请选择您想告警的时间段
    </view>
    <!--离岗时长配置，仅离岗人员识别算法显示-->
    <view
      class="duration"
      v-if="currentAlgorithmNeedTime"
    >
      <!--提示-->
      <view class="remind">
        <image
          src="/static/images/device/monitor/icon_remind.png"
          class="icon"
        />
        请定义人员离岗时长触发离岗告警（单位：默认分钟）
      </view>
      <!--时长-->
      <view class="duration-config">
        <view class="duration-config-label">离岗时长</view>
        <u-number-box
          v-model="departureTime"
          :max="60"
          integer
        />
      </view>
    </view>
    <!--提示-->
    <view class="remind">
      <image
        src="/static/images/device/monitor/icon_remind.png"
        class="icon"
      />
      默认选定的时间段每天启用，可“新增”添加多个时间段
    </view>
    <!--告警时段列表-->
    <view
      class="list"
      :style="{ height: currentAlgorithmNeedTime ? 'calc(100% - 256rpx)' : 'calc(100% - 90rpx)' }"
      v-if="deployList.length > 0"
    >
      <view
        class="list-item"
        v-for="(item, index) in deployList"
        :key="index"
        @click="onCheckTime(index)"
      >
        <!--起始时间-->
        <view class="time">
          <!--描述-->
          <view class="time-label">起始时间</view>
          <!--提示语-->
          <view
            class="time-placeholder"
            v-if="STATIC_EMPTY_LIST.includes(item.startTime)"
          >
            -请选择-
          </view>
          <view
            class="time-info"
            v-else
          >
            <!--时期-->
            <view class="period">
              {{ echoPeriod(item.startTime) }}
            </view>
            <!--时间-->
            <view class="value">
              {{ echoTime(item.startTime) }}
            </view>
          </view>
        </view>
        <!--分隔-->
        <view class="separate">至</view>
        <!--终止时间-->
        <view class="time">
          <!--描述-->
          <view class="time-label">终止时间</view>
          <!--提示语-->
          <view
            class="time-placeholder"
            v-if="STATIC_EMPTY_LIST.includes(item.endTime)"
          >
            -请选择-
          </view>
          <view
            class="time-info"
            v-else
          >
            <!--时期-->
            <view class="period">
              {{ echoPeriod(item.endTime) }}
            </view>
            <!--时间-->
            <view class="value">
              {{ echoTime(item.endTime) }}
            </view>
          </view>
        </view>
        <!--星期-->
        <view class="week">
          {{ item.week }}
        </view>
        <!--删除-->
        <image
          src="/static/images/device/deploy/icon_delete.png"
          class="delete"
          @click.stop="onDelete(index)"
        />
      </view>
    </view>
    <!--列表为空-->
    <view
      class="empty"
      :style="{ height: currentAlgorithmNeedTime ? 'calc(100% - 256rpx)' : 'calc(100% - 90rpx)' }"
      v-else
    >
      <image
        src="/static/images/device/deploy/icon_time_empty.png"
        class="empty-icon"
      />
      <text class="empty-label">请点击“+”添加时间段</text>
    </view>
    <!--新增按钮-->
    <view
      class="add"
      @click="onAdd"
    >
      <image
        src="/static/images/device/deploy/icon_add.png"
        class="icon"
      />
    </view>
    <!--时间选择-->
    <comp-time-picker
      ref="timePicker"
      @confirm="onConfirm"
    />
  </view>
</template>

<script>
import CompTimePicker from "@/pages/device/deploy/components/comp-time-picker/index.vue";
export default {
  name: "TimeConfiguration",
  components: {
    CompTimePicker,
  },
  props: {
    // 选中算法
    currentAlgorithmId: {
      type: [Number, String],
      default: "",
    },
    // 告警时段列表
    alarmPeriodList: {
      type: Array,
      default: () => [],
    },
    // 选中算法是否需要设置间隔时间
    currentAlgorithmNeedTime: {
      type: Boolean,
      default: false,
    },
    // 离岗时长
    currentDepartureTime: {
      type: Number,
      default: 1,
    },
  },
  data() {
    return {
      // 选中告警时段序号
      currentIndex: "",
    };
  },
  computed: {
    // 布防时段
    deployList: {
      get() {
        return this.alarmPeriodList;
      },
      set(val) {
        this.$emit("update:alarmPeriodList", val);
      },
    },
    // 离岗时长
    departureTime: {
      get() {
        return this.currentDepartureTime;
      },
      set(val) {
        this.$emit("update:currentDepartureTime", val);
      },
    },
  },
  beforeCreate() {
    // 空数组
    this.STATIC_EMPTY_LIST = ["", null];
  },
  methods: {
    /**
     * 删除告警时段
     * @param index 序号
     */
    onDelete(index) {
      this.deployList.splice(index, 1);
    },
    /**
     * 新增s告警时段
     */
    onAdd() {
      this.deployList.push({
        startTime: "",
        endTime: "",
      });
    },
    /**
     * 选择告警时段
     * @param index 序号
     */
    onCheckTime(index) {
      this.currentIndex = index;
      this.$refs.timePicker.open();
    },
    /**
     * 时间选择器确认回调事件
     * @param val 值
     */
    onConfirm(val) {
      this.deployList.splice(this.currentIndex, 1, {
        week: val.week,
        startTime: val.startTime,
        endTime: val.endTime,
      });
    },
    /**
     * 回显时间
     * @param time 时间
     */
    echoTime(time) {
      if (time > 12) time = time - 12;
      return time >= 10 ? `${time}:00` : `0${time}:00`;
    },
    /**
     * 回显时段
     * @param time 时间
     */
    echoPeriod(time) {
      return time > 12 ? "下午" : "上午";
    },
  },
};
</script>

<style scoped lang="scss">
.time-configuration {
  width: 100%;
  height: 100%;
  position: relative;
  .remind {
    width: 100%;
    height: 34rpx;
    font-weight: 400;
    font-size: 24rpx;
    color: rgba(34, 34, 34, 0.4);
    display: flex;
    align-items: center;
    margin-bottom: 6rpx;
    padding: 0 40rpx;
    box-sizing: border-box;
    .icon {
      width: 28rpx;
      height: 28rpx;
      margin-right: 8rpx;
    }
    &:nth-child(3) {
      margin-bottom: 16rpx;
    }
  }
  .duration {
    width: 100%;
    height: 150rpx;
    padding: 0 40rpx;
    box-sizing: border-box;
    margin-bottom: 16rpx;
    .remind {
      padding: 0;
      margin-bottom: 16rpx;
    }
    &-config {
      width: 100%;
      height: 100rpx;
      background: #ffffff;
      border-radius: 8rpx;
      padding: 0 32rpx;
      box-sizing: border-box;
      display: flex;
      align-items: center;
      justify-content: space-between;
      &-label {
        height: 44rpx;
        font-size: 32rpx;
        color: #222222;
      }
      ::v-deep .u-number-box {
        &__minus,
        &__plus {
          width: 60rpx;
          height: 60rpx;
          background: #ffffff !important;
          border: 1rpx solid #9d9d9d;
          border-radius: 8rpx;
        }
        &__input {
          background: none !important;
          width: 158rpx !important;
        }
      }
    }
  }
  .list {
    width: 100%;
    height: calc(100% - 256rpx);
    overflow: auto;
    padding: 0 40rpx;
    box-sizing: border-box;
    &-item {
      width: 100%;
      height: 128rpx;
      background: #ffffff;
      border-radius: 8rpx;
      position: relative;
      display: flex;
      align-items: center;
      padding: 26rpx 114rpx 28rpx 80rpx;
      box-sizing: border-box;
      margin-bottom: 16rpx;
      .time {
        width: calc((100% - 132rpx) / 2);
        height: 100%;
        &-label {
          width: 100%;
          height: 28rpx;
          font-weight: 400;
          font-size: 20rpx;
          color: #1e2128;
        }
        &-info {
          width: 100%;
          height: 50rpx;
          display: flex;
          align-items: center;
          .period {
            width: 48rpx;
            height: 34rpx;
            font-weight: 400;
            font-size: 24rpx;
            color: #1e2128;
            margin-right: 16rpx;
          }
          .value {
            width: calc(100% - 64rpx);
            height: 50rpx;
            font-weight: 500;
            font-size: 36rpx;
            color: #1e2128;
          }
        }
        &-placeholder {
          width: 100%;
          height: 34rpx;
          font-weight: 400;
          font-size: 24rpx;
          color: rgba(30, 33, 40, 0.5);
          margin-top: 4rpx;
        }
      }
      .separate {
        width: 28rpx;
        height: 40rpx;
        font-weight: 400;
        font-size: 28rpx;
        color: rgba(30, 33, 40, 0.5);
        margin: 0 52rpx;
      }
      .delete {
        width: 52rpx;
        height: 52rpx;
        position: absolute;
        right: 0;
        top: 0;
      }
      .week {
        width: 52rpx;
        height: 36rpx;
        font-weight: 400;
        font-size: 26rpx;
        color: #1e2128;
        position: absolute;
        right: 42rpx;
        bottom: 34rpx;
      }
      &:last-child {
        margin-bottom: 0;
      }
    }
  }
  .empty {
    width: 100%;
    height: calc(100% - 256rpx);
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    &-icon {
      width: 464rpx;
      height: 244rpx;
      margin-bottom: 32rpx;
    }
    &-label {
      font-weight: 400;
      font-size: 28rpx;
      color: #a6b0ba;
      line-height: 40rpx;
    }
  }
  .add {
    width: 112rpx;
    height: 112rpx;
    background: #ffffff;
    border: 1rpx solid rgba(34, 34, 34, 0.1);
    box-shadow: 0 10rpx 16rpx 0 rgba(62, 101, 229, 0.1);
    border-radius: 50%;
    position: absolute;
    left: 50%;
    bottom: 34rpx;
    transform: translateX(-50%);
    display: flex;
    align-items: center;
    justify-content: center;
    .icon {
      width: 40rpx;
      height: 40rpx;
    }
  }
}
</style>
