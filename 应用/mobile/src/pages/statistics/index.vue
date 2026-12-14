<template>
  <!--人流分析-->
  <view class="statistics">
    <!--头部标题-->
    <view class="statistics-header">
      <!--返回图标-->
      <image
        src="/static/images/components/navbar_back.png"
        class="statistics-header-back"
        @click="onBack"
      />
      <!--标题-->
      <text class="statistics-header-title">人流分析</text>
      <!--设备选择-->
      <view
        class="statistics-header-device"
        @click="onPopup"
      >
        <text class="name">{{ currentDeviceName }}</text>
        <image
          src="@/static/images/statistics/icon_down.png"
          class="icon"
        />
      </view>
    </view>
    <!--日期选择-->
    <view
      class="statistics-date"
      @click="onOpen"
    >
      <image
        src="@/static/images/statistics/icon_date.png"
        class="statistics-date-icon"
      />
      <text class="statistics-date-label">{{ currentDate }}</text>
    </view>
    <!--数量统计-->
    <view class="statistics-count">
      <view
        class="statistics-count-item"
        v-for="(item, index) in fieldList"
        :key="index"
      >
        <image
          :src="item.icon"
          class="icon"
        />
        <text class="count">{{ item.count }}</text>
        <text class="label">{{ item.label }}</text>
        <!--分割线-->
        <view
          class="split"
          v-if="index === 0"
        />
      </view>
    </view>
    <!--表格-->
    <view class="statistics-chart">
      <!--表格头部-->
      <view class="statistics-chart-header">
        <text class="title">实时统计</text>
        <u-subsection
          :list="modeList"
          :current="currentModeIndex"
          keyName="label"
          mode="button"
          active-color="#335EE9"
          inactive-color="rgba(34, 34, 34, 0.7)"
          @change="onChangeMode"
        />
      </view>
      <!--表格内容-->
      <view
        id="statisticsChart"
        class="statistics-chart-content"
        :option="option"
        :change:option="echarts.update"
        v-show="!isEmpty"
      />
      <!--内容为空-->
      <view
        class="statistics-chart-empty"
        v-show="isEmpty"
      >
        <image
          src="@/static/images/statistics/icon_empty.png"
          class="icon"
        />
        <text class="label">暂无统计数据</text>
      </view>
    </view>
    <!--提示-->
    <view class="statistics-remind">右上角可切换摄像头</view>
    <!--日历-->
    <comp-calendar
      :date="currentDate"
      ref="calendar"
      @confirm="onConfirmDate"
    />
    <!--设备选择弹出层-->
    <uni-popup
      ref="popup"
      type="center"
      @change="onChangePopup"
    >
      <view class="statistics-popup">
        <view
          v-for="(item, index) in deviceList"
          :key="index"
          class="statistics-popup-item"
          :class="{ 'statistics-popup-item__active': item.channelId === searchForm.channelId }"
          @click="onChangeDevice(item)"
        >
          {{ item.name }}
        </view>
      </view>
    </uni-popup>
  </view>
</template>

<script>
import CompCalendar from "@/pages/device/monitor/components/comp-calendar/index.vue";
import { formatTime } from "@/utils/common";
import { getOverlineStat } from "@/api/statistics";
import { getVideoList } from "@/api/device/monitor";
import { toast } from "@/plugins/message";

export default {
  name: "Statistics",
  components: {
    CompCalendar,
  },
  data() {
    return {
      // 字段列表
      fieldList: [
        {
          label: "实时总人流",
          count: 0,
          icon: "/static/images/statistics/icon_total_flow.png",
        },
        {
          label: "实时流入量",
          count: 0,
          icon: "/static/images/statistics/icon_inflow.png",
        },
      ],
      // 表格模式列表
      modeList: [
        {
          label: "日",
          value: 0,
        },
        {
          label: "周",
          value: 6,
        },
        {
          label: "月",
          value: 29,
        },
      ],
      // 选择日期
      currentDate: formatTime(new Date().getTime(), "yyyy-MM-dd"),
      // 选择设备名称
      currentDeviceName: "",
      // 设备列表
      deviceList: [],
      // 查询表单
      searchForm: {
        startTime: "",
        endTime: "",
        channelId: "",
      },
      // 分段器选中序号
      currentModeIndex: 0,
      // 图表配置项
      option: {},
      // 是否为空
      isEmpty: true,
      // 默认提示语
      defaultLabel: "暂无设备",
    };
  },
  onShow() {
    this.getVideoList();
  },
  methods: {
    /**
     * 获取设备列表
     */
    getVideoList() {
      getVideoList().then((res) => {
        this.deviceList = res.data;
        if (this.deviceList.length) {
          this.currentDeviceName = this.deviceList[0].name;
          this.searchForm.channelId = this.deviceList[0].channelId;
          this.getStatisticsData();
        }
      });
    },
    /**
     * 初始化图表
     * @param xAxisData 横坐标列表
     * @param totalFlowData 总人流人数列表
     * @param inflowData 流入量列表
     */
    initChart(xAxisData, totalFlowData, inflowData) {
      this.option = {
        legend: {
          top: 10,
          left: 0,
          height: 20,
          itemGap: 16,
          itemWidth: 8,
          itemHeight: 8,
          icon: "circle",
          textStyle: {
            color: "rgba(34, 34, 34, 0.7)",
            fontSize: 14,
            lineHeight: 20,
          },
          data: [
            {
              name: "总人流人数",
              itemStyle: {
                color: "#436FFF",
              },
            },
            {
              name: "流入量",
              itemStyle: {
                color: "#00FFF0",
              },
            },
          ],
        },
        tooltip: {
          trigger: "axis",
          axisPointer: {
            type: "shadow",
            shadowStyle: {
              color: "#436FFF14",
            },
          },
          textStyle: {
            textShadowBlur: 10,
            textShadowColor: "transparent",
          },
        },
        grid: {
          left: "2%",
          right: "3%",
          bottom: "3%",
          containLabel: true,
        },
        xAxis: {
          type: "category",
          boundaryGap: true,
          axisLine: {
            lineStyle: {
              color: "#00000026",
            },
          },
          axisTick: {
            show: false,
          },
          axisLabel: {
            color: "#959595",
            lineHeight: 20,
            interval: 0,
          },
          data: xAxisData,
        },
        yAxis: {
          type: "value",
          axisLabel: {
            color: "#959595",
            lineHeight: 17,
          },
          splitLine: {
            lineStyle: {
              color: "#0000000D",
              type: "dashed",
            },
          },
        },
        dataZoom: [
          {
            // 设置滚动条的隐藏与显示
            show: true,
            // 设置滚动条类型
            type: "slider",
            // 设置背景颜色
            backgroundColor: "#F7F8FA",
            // 设置选中范围的填充颜色
            fillerColor: "#E0E0E0",
            // 设置边框颜色
            borderColor: "none",
            // 设置边框圆角
            borderRadius: 2,
            // 是否显示detail，即拖拽时候显示详细数值信息
            showDetail: false,
            // 数据窗口范围的起始数值
            startValue: 0,
            // 数据窗口范围的结束数值（一页显示多少条数据）
            endValue: 3,
            // empty：当前数据窗口外的数据，被设置为空。不会影响其他轴的数据范围
            filterMode: "empty",
            // 设置滚动条宽度，相对于盒子宽度
            width: 155,
            // 设置滚动条高度
            height: 4,
            // 设置滚动条显示位置
            left: "center",
            // 是否锁定选择区域（或叫做数据窗口）的大小
            zoomLock: true,
            // 控制手柄的尺寸
            handleSize: 0,
            // dataZoom-slider组件离容器下侧的距离
            bottom: 0,
            // 设置移动手柄的大小
            moveHandleSize: 0,
            // 是否显示数据阴影
            showDataShadow: false,
            // 是否开启刷选功能
            brushSelect: false,
          },
          {
            // 没有下面这块的话，只能拖动滚动条，
            // 鼠标滚轮在区域内不能控制外部滚动条
            type: "inside",
            // 滚轮是否触发缩放
            zoomOnMouseWheel: false,
            // 鼠标滚轮触发滚动
            moveOnMouseMove: true,
            moveOnMouseWheel: true,
          },
        ],
        series: [
          {
            name: "总人流人数",
            type: "line",
            symbol: "circle",
            itemStyle: {
              color: "#436FFF",
            },
            lineStyle: {
              color: "#436FFF",
              type: "dotted",
            },
            areaStyle: {
              color: {
                type: "linear",
                x: 0,
                y: 0,
                x2: 0,
                y2: 1,
                colorStops: [
                  {
                    offset: 0,
                    color: "#C2D1FFFF", // 0% 处的颜色
                  },
                  {
                    offset: 1,
                    color: "#FFFFFF00", // 100% 处的颜色
                  },
                ],
                global: false, // 缺省为 false
              },
            },
            data: totalFlowData,
          },
          {
            name: "流入量",
            type: "line",
            symbol: "circle",
            itemStyle: {
              color: "#00FFF0",
            },
            lineStyle: {
              color: "#00FFF0",
              type: "dotted",
            },
            areaStyle: {
              color: {
                type: "linear",
                x: 0,
                y: 0,
                x2: 0,
                y2: 1,
                colorStops: [
                  {
                    offset: 0,
                    color: "#66FFF480", // 0% 处的颜色
                  },
                  {
                    offset: 1,
                    color: "#FFFFFF17", // 100% 处的颜色
                  },
                ],
                global: false, // 缺省为 false
              },
            },
            data: inflowData,
          },
        ],
      };
    },
    /**
     * 打开日历
     */
    onOpen() {
      if (!this.deviceList.length) {
        toast(this.defaultLabel);
        return;
      }
      this.$refs.calendar.open();
    },
    /**
     * 日历确认回调
     * @param date 日期
     */
    onConfirmDate(date) {
      this.currentDate = date;
      this.getStatisticsData();
    },
    /**
     * 打开设备弹出层
     */
    onPopup() {
      if (!this.deviceList.length) {
        toast(this.defaultLabel);
        return;
      }
      this.$refs.popup.open();
    },
    /**
     * 弹出层组件状态发生变化触发
     * @param e 详情
     */
    onChangePopup(e) {
      e.show && uni.hideTabBar();
      !e.show && uni.showTabBar();
    },
    /**
     * 分段器切换事件
     * @param index 序号
     */
    onChangeMode(index) {
      if (!this.deviceList.length) {
        toast(this.defaultLabel);
        return;
      }
      this.currentModeIndex = index;
      this.getStatisticsData();
    },
    /**
     * 切换设备
     * @param item 设备信息
     */
    onChangeDevice(item) {
      this.searchForm.channelId = item.channelId;
      this.currentDeviceName = item.name;
      this.$refs.popup.close();
      this.getStatisticsData();
    },
    /**
     * 获取统计数据
     */
    getStatisticsData() {
      const endTimeStamp = new Date(this.currentDate).getTime();
      const startTimeStamp = endTimeStamp - 24 * 60 * 60 * 1000 * this.modeList[this.currentModeIndex].value;
      this.searchForm.endTime = formatTime(new Date(endTimeStamp), "yyyy-MM-dd 23:59:59");
      this.searchForm.startTime = formatTime(new Date(startTimeStamp).getTime(), "yyyy-MM-dd 00:00:00");
      getOverlineStat(this.searchForm)
        .then((res) => {
          this.fieldList[0].count = res.data.total;
          this.fieldList[1].count = res.data.inflow;
          this.isEmpty = res.data.xAxisList.length === 0;
          this.$nextTick(() => {
            !this.isEmpty && this.initChart(res.data.xAxisList, res.data.totalList, res.data.inflowList);
          });
        })
        .catch(() => {
          this.fieldList[0].count = 0;
          this.fieldList[1].count = 0;
          this.isEmpty = true;
        });
    },
    /**
     * 返回
     */
    onBack() {
      this.$tab.navigateBack(1);
    },
  },
};
</script>

<script module="echarts" lang="renderjs">
import * as echarts from "echarts";
export default {
	data() {
		return {
			// 图表实例
			chartContext: null,
		}
	},
	methods: {
		/**
		 * 实例化图表
		 */
		initEcharts(option) {
			if(!this.chartContext) this.chartContext = echarts.init(document.getElementById("statisticsChart"), "echartsConfig");
			this.chartContext.setOption(option);
		},
		/**
		 * 监听配置变化
		 * @param newVal 新值
		 */
		update(newVal) {
		  try{
		    document.getElementById("statisticsChart") && newVal && this.initEcharts(newVal);
		  }catch(error){
		    console.error('错误',error);
		  }
		}
	}
}
</script>

<style scoped lang="scss">
.statistics {
  width: 100%;
  height: 100%;
  padding: calc(32rpx + var(--status-bar-height)) 40rpx 78rpx;
  box-sizing: border-box;
  background: transparent url("@/static/images/serve/background.png") center/100% 100%;
  position: relative;
  &-header {
    width: 100%;
    height: 56rpx;
    margin-bottom: 16rpx;
    display: flex;
    align-items: center;
    justify-content: space-between;
    position: relative;
    padding-left: 56rpx;
    box-sizing: border-box;
    &-back {
      width: 48rpx;
      height: 48rpx;
      position: absolute;
      left: 0;
      top: 6rpx;
    }
    &-title {
      height: 56rpx;
      font-weight: 700;
      font-size: 40rpx;
      color: #0d0d0d;
    }
    &-device {
      height: 44rpx;
      display: flex;
      align-items: center;
      .name {
        font-weight: 400;
        font-size: 32rpx;
        color: #0d0d0d;
      }
      .icon {
        width: 32rpx;
        height: 32rpx;
      }
    }
  }
  &-date {
    width: 256rpx;
    height: 48rpx;
    border: 1rpx solid #222222;
    border-radius: 25rpx;
    margin-bottom: 16rpx;
    padding: 0 28rpx;
    box-sizing: border-box;
    display: flex;
    align-items: center;
    &-icon {
      width: 28rpx;
      height: 28rpx;
      margin-right: 10rpx;
    }
    &-label {
      font-weight: 400;
      font-size: 28rpx;
      color: #222222;
      line-height: 40rpx;
    }
  }
  &-count {
    width: 100%;
    height: 216rpx;
    background: #ffffff;
    border-radius: 16rpx;
    margin-bottom: 32rpx;
    display: flex;
    padding: 46rpx 0 44rpx;
    box-sizing: border-box;
    &-item {
      width: 50%;
      height: 100%;
      padding-left: 124rpx;
      box-sizing: border-box;
      position: relative;
      .icon {
        width: 64rpx;
        height: 82rpx;
        margin-right: 18rpx;
        position: absolute;
        left: 42rpx;
        top: 24rpx;
      }
      .count {
        font-weight: 700;
        font-size: 64rpx;
        color: #0d0d0d;
        line-height: 90rpx;
        display: block;
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }
      .label {
        font-weight: 400;
        font-size: 24rpx;
        color: rgba(34, 34, 34, 0.65);
        line-height: 36rpx;
        display: block;
      }
      .split {
        width: 2rpx;
        height: 64rpx;
        background-color: #ebedf0;
        position: absolute;
        right: 0;
        top: 50%;
        transform: translateY(-50%);
      }
    }
  }
  &-chart {
    width: 100%;
    height: 654rpx;
    background: #ffffff;
    border-radius: 16rpx;
    padding: 40rpx 32rpx 32rpx;
    box-sizing: border-box;
    &-header {
      width: 100%;
      height: 48rpx;
      display: flex;
      align-items: center;
      justify-content: space-between;
      .title {
        font-weight: 600;
        font-size: 28rpx;
        color: #222222;
        line-height: 40rpx;
      }
      ::v-deep .u-subsection {
        width: 192rpx;
        height: 48rpx;
        border-radius: 8rpx;
        padding: 0;
        background: rgba(34, 34, 34, 0.04) !important;
        &__item {
          border: none !important;
          &__text {
            font-weight: 500 !important;
          }
        }
        &__bar {
          background-color: rgba(67, 111, 255, 0.14) !important;
          border-radius: 0 !important;
        }
      }
    }
    &-content {
      width: 100%;
      height: calc(100% - 48rpx);
    }
    &-empty {
      width: 100%;
      height: calc(100% - 48rpx);
      display: flex;
      align-items: center;
      justify-content: center;
      position: relative;
      .icon {
        width: 560rpx;
        height: 420rpx;
      }
      .label {
        position: absolute;
        font-size: 28rpx;
        color: #8c8c8c;
        line-height: 48rpx;
        bottom: 62rpx;
      }
    }
  }
  &-remind {
    width: calc(100% - 80rpx);
    height: 36rpx;
    font-weight: 400;
    font-size: 24rpx;
    color: #2222224d;
    text-align: center;
    line-height: 36rpx;
    position: absolute;
    bottom: 78rpx;
  }
  &-popup {
    width: 340rpx;
    max-height: 508rpx;
    overflow-y: auto;
    background-color: #ffffff;
    border-radius: 16rpx;
    padding: 8rpx 0;
    box-sizing: border-box;
    position: fixed;
    top: calc(170rpx + var(--status-bar-height));
    right: 40rpx;
    &-item {
      width: 100%;
      height: 82rpx;
      padding: 24rpx 40rpx;
      box-sizing: border-box;
      font-weight: 600;
      font-size: 24rpx;
      color: #222222;
      line-height: 34rpx;
      &__active {
        background-color: rgba(34, 34, 34, 0.08);
      }
    }
  }
}
</style>
