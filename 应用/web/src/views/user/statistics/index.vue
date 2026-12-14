<template>
  <div class="statistics">
    <!-- 资源包表单的盒子 -->
    <vbw-box is-form>
      <el-form
        :model="form"
        inline
      >
        <el-form-item label="设备:">
          <el-select
            v-model="form.deviceId"
            placeholder="请选择设备"
          >
            <el-option
              v-for="item in deviceList"
              :key="item.id"
              :label="item.name"
              :value="item.channelId"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="时间:">
          <el-date-picker
            v-model="form.timeRange"
            type="datetimerange"
            :picker-options="pickerOptions"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            value-format="yyyy-MM-dd HH:mm:ss"
            :editable="false"
            :clearable="false"
            popper-class="no-clear"
          />
        </el-form-item>
        <el-form-item>
          <el-button @click="onReset">重 置</el-button>
          <el-button
            @click="onSearch"
            type="primary"
          >
            查 询
          </el-button>
        </el-form-item>
      </el-form>
    </vbw-box>
    <vbw-box is-margin>
      <vbw-title title="人流统计" />
      <div class="cards">
        <div
          v-for="(item, index) in cardList"
          :key="index"
          :class="item.name"
          class="card"
        >
          <img
            class="image"
            :src="require(`@/assets/images/user/statistics/${item.name}.png`)"
          />
          <div class="content">
            <span class="title">{{ item.title }}</span>
            <div class="quantity">
              <span class="num">{{ item.num }}</span>
              <span class="unit">个</span>
            </div>
          </div>
        </div>
      </div>
      <!-- echarts表格 -->
      <div
        class="echarts"
        ref="statisticsMap"
      />
    </vbw-box>
  </div>
</template>

<script>
import { formatTime } from "@/utils/common";
import { getOverlineStat, getVideoList } from "@/api/user/statistics";

export default {
  name: "UserStatistics",
  data() {
    return {
      form: {
        deviceId: "",
        // 当前时间
        timeRange: [formatTime(new Date(), "yyyy-MM-dd 00:00:00"), formatTime(new Date(), "yyyy-MM-dd HH:mm:00")],
      },
      // 设备列表
      deviceList: [],
      // 卡片列表
      cardList: [
        {
          name: "cumulative",
          title: "实时总人流",
          num: "0",
        },
        {
          name: "inflow",
          title: "实时流入量",
          num: "0",
        },
      ],
      pickerOptions: Object.freeze({
        disabledDate(time) {
          return time.getTime() > Date.now();
        },
        shortcuts: [
          {
            text: "最近一周",
            onClick(picker) {
              const end = new Date();
              const start = new Date();
              start.setTime(start.getTime() - 3600 * 1000 * 24 * 7);
              picker.$emit("pick", [start, end]);
            },
          },
          {
            text: "最近一个月",
            onClick(picker) {
              const end = new Date();
              const start = new Date();
              start.setTime(start.getTime() - 3600 * 1000 * 24 * 30);
              picker.$emit("pick", [start, end]);
            },
          },
          {
            text: "最近三个月",
            onClick(picker) {
              const end = new Date();
              const start = new Date();
              start.setTime(start.getTime() - 3600 * 1000 * 24 * 90);
              picker.$emit("pick", [start, end]);
            },
          },
        ],
      }),
    };
  },
  beforeCreate() {
    this.TOTAL_PEOPLE = "总人流人数";
    this.INFLOW = "流入量";
  },
  created() {
    this.getDeviceList();
  },
  methods: {
    /**
     * 获取设备列表
     */
    getDeviceList() {
      getVideoList().then((res) => {
        const data = res.data;
        this.deviceList = data;
        this.form.deviceId = (data && data.length > 0 && data[0].channelId) || "";
        // 获取到设备之后，获取数据
        this.getStatisticData();
      });
    },
    /**
     * 获取数据
     */
    getStatisticData() {
      // 请求参数
      const params = {
        channelId: this.form.deviceId,
      };
      if (this.form.timeRange && this.form.timeRange.length > 0) {
        params.startTime = this.form.timeRange[0];
        params.endTime = this.form.timeRange[1];
      }
      getOverlineStat(params)
        .then((res) => {
          const data = res.data;
          this.cardList[0].num = data.total;
          this.cardList[1].num = data.inflow;
          this.$nextTick(() => {
            this.drawMap(data);
          });
        })
        .catch(() => {
          this.cardList = this.$options.data().cardList;
          this.$nextTick(() => {
            this.drawMap();
          });
        });
    },
    /**
     *  查询
     */
    onSearch() {
      this.getStatisticData();
    },
    /**
     * 重置
     */
    onReset() {
      this.form = this.$options.data().form;
      this.onSearch();
    },
    /**
     * 绘制表格
     */
    drawMap(eData = {}) {
      // 获取echarts实例
      const statisticsChart = this.$echarts.init(this.$refs.statisticsMap);
      const option = {
        // 图例
        legend: {
          top: 10,
          right: 0,
          height: 20,
          itemGap: 16,
          textStyle: {
            color: "#00000099",
            fontSize: 14,
          },
          data: [
            {
              name: this.TOTAL_PEOPLE,
              itemStyle: {
                color: "#436FFF",
              },
            },
            {
              name: this.INFLOW,
              itemStyle: {
                color: "#00FFF0",
              },
            },
          ],
        },
        // 提示框
        tooltip: {
          trigger: "axis",
          axisPointer: {
            type: "line",
            lineStyle: {
              color: "#9EB4FF",
              width: 2,
              type: "solid",
              shadowColor: "#00f",
              shadowBlur: 20,
              opacity: 1,
            },
          },
          textStyle: {
            textShadowBlur: 10,
            textShadowColor: "transparent",
          },
        },
        // 网格
        grid: {
          left: "2%",
          right: "4%",
          bottom: "3%",
          containLabel: true,
        },
        // x轴
        xAxis: {
          type: "category",
          boundaryGap: [5, 5],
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
          },
          data: eData.xAxisList || [],
        },
        // y轴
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
        // 数据缩放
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
            endValue: 10,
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
            name: this.TOTAL_PEOPLE,
            type: "line",
            symbol: "circle",
            symbolSize: 8,
            itemStyle: {
              color: "#436FFF",
            },
            lineStyle: {
              color: "#436FFF",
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
            data: eData.totalList || [],
          },
          {
            name: this.INFLOW,
            type: "line",
            symbol: "circle",
            symbolSize: 8,
            itemStyle: {
              color: "#00FFF0",
            },
            lineStyle: {
              color: "#00FFF0",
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
            data: eData.inflowList || [],
          },
        ],
      };
      statisticsChart.setOption(option);
    },
  },
};
</script>
<style lang="scss">
.no-clear {
  .el-picker-panel__footer {
    .el-button--text {
      display: none;
    }
  }
}
</style>
<style scoped lang="scss">
.statistics {
  height: 100%;
  ::v-deep .vbw-box:first-child {
    .el-form {
      &-item:last-child {
        float: right;
      }
    }
  }
  ::v-deep .vbw-box:nth-child(2) {
    height: calc(100% - 96px);
    .vbw-box-content {
      height: 100%;
      display: flex;
      flex-direction: column;
      gap: 16px;
    }
  }
  .cards {
    display: flex;
    align-items: center;
    gap: 24px;
    padding: 0 20px;
    .card {
      width: 434px;
      padding: 34px;
      border-radius: 8.59px;
      display: flex;
      align-items: center;
      gap: 40px;
      .image {
        height: 74px;
        width: 74px;
      }
      .content {
        .title {
          font-weight: 400;
          font-size: 22px;
          color: #000000d9;
        }
        .quantity {
          .num {
            width: 102px;
            height: 65px;
            font-family: PingFangSC-Semibold, serif;
            font-weight: 600;
            font-size: 46px;
            color: #4d4d4d;
          }
          .unit {
            font-weight: 400;
            font-size: 22px;
            color: #000000d9;
          }
        }
      }
    }
    .cumulative {
      background-image: linear-gradient(180deg, #e4eeff 0%, #ffffff 100%);
      border: 1.5px solid #bbc8f3;
    }
    .inflow {
      background-image: linear-gradient(180deg, #e4fff6 0%, #ffffff 100%);
      border: 1.5px solid #afeee2;
    }
  }
  .echarts {
    width: 100%;
    height: 100%;
  }
}
</style>
