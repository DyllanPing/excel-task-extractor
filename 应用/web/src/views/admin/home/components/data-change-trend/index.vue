<!--
 - @author changzhu
 - @time 2024/8/27
 - @description 数据变化趋势
-->
<template>
  <div class="data-change-trend">
    <div class="title">
      <vbw-title title="数据变化趋势" />
      <!-- 更新时间 --> 
      <div class="update-time">
        <img 
          src="@/assets/images/admin/home/update_time.png" 
          alt="更新时间" 
          class="update-time-icon"
        >
        <span class="update-time-title">
          更新时间
        </span>
        {{ updateTime }}
      </div>
    </div>
    <!--  折线图  -->
    <div id="trendCharts" ref="trendCharts" />
  </div>
</template>

<script>
import { resourceTrend } from "@/api/admin/home";
export default {
  name: "DataChangeTrend",
  data() {
    return {
      // 存储echarts实例
      myChart: null,
      // 折线图数据
      changTrendDate: [],
      // 更新时间
      updateTime:"",
    };
  },
  mounted() {
    // 获取地图数据
    this.getResourceTrend();
  },
  methods: {
    /**
     * 折线图数据
     */
    getResourceTrend() {
      resourceTrend().then((res) => {
        this.changTrendDate = res.data;
        this.updateTime = res.data ? res.data[res.data.length-1].statisticalDate.slice(0,10) + " 23:59:59" : "";
        this.getEcharts();
      });
    },
    /**
     * 绘制echarts
     */
    getEcharts() {
      this.myChart = this.$echarts.init(this.$refs.trendCharts)
      const option = {
        grid: {
          left: "0",
          right: "0",
          bottom: "0",
          top: "15%",
          containLabel: true,
        },
        legend: {
          right: 0,
          top: 12,
          data: ["总用户量", "总资源包量"],
        },
        tooltip: {
          trigger: "axis",
          axisPointer: {
            type: "line",
            lineStyle: {
              color: "#2D68F6",
              width: 1,
            },
          },
          padding: [12, 11, 19, 12],
          formatter: (params) => {
            return params
              .map((item, index) => {
                let re = "";
                if (index === 0) re += `<div class="name">${item.axisValue}</div>`;
                re += ` <div class="data">
                          <div class="circle" style="background:${item.color};"></div>
                          <div class="title">${item.seriesName}</div>
                          <div class="num">${item.value}个</div>
                          </br>
                      </div>  `;
                return re;
              })
              .join("");
          },
        },
        // x轴
        xAxis: [
          {
            type: "category",
            //坐标轴两边留白
            boundaryGap: ["0", "1%"],
            data: this.changTrendDate.map((item) => {
              return item.statisticalDate.slice(5,10);
            }),
            axisTick: {
              show: false,
            },
            //坐标轴刻度标签
            axisLabel: {
              fontWeight: 400,
              fontSize: 12,
              color: "#000000a6",
            },
            //坐标轴轴线
            axisLine: {
              lineStyle: {
                color: "#0000001a",
                width: 1,
                type: "solid",
              },
            },
          },
        ],
        yAxis: [
          {
            type: "value",
            splitLine: {
              // Y轴-分隔线
              show: true,
              lineStyle: {
                color: "#0000001a",
                type: [10, 5],
                dashOffset: 5,
              },
            },
            // 坐标轴刻度标签
            axisLabel: {
              fontWeight: 400,
              fontSize: 12,
              color: "#00000073",
            },
            min: 0,
            minInterval: 1,
          },
        ],
        series: [
          // 总用户量
          {
            name: "总用户量",
            type: "line",
            smooth: true,
            data: this.changTrendDate.map((item) => {
              return item.userCount;
            }),
            symbol: "circle",
            symbolSize: 8,
            itemStyle: {
              color: "#5386F7",
              borderColor: "#FFFFFF",
              borderWidth: 2,
            },
            lineStyle: {
              color: "#5386F7",
            },
            areaStyle: {
              // 区域颜色
              color: new this.$echarts.graphic.LinearGradient(0, 0, 0, 1, [
                { offset: 0, color: "rgba(236, 244, 253, 0.7)" },
                { offset: 1, color: "#FFFFFF" },
              ]),
              global: false,
            },
            // 鼠标悬浮时样式
            emphasis: {
              itemStyle: {
                color: "#ffffff",
                borderColor: "#5386F7",
                borderWidth: 2.5,
              },
            },
          },
          {
            name: "总资源包量",
            type: "line",
            smooth: true,
            data: this.changTrendDate.map((item) => {
              return item.resourceCount;
            }),
            symbol: "circle",
            symbolSize: 8,
            itemStyle: {
              color: "#4FCFD2",
              borderColor: "#FFFFFF",
              borderWidth: 2,
            },
            lineStyle: {
              color: "#4FCFD2",
            },
            areaStyle: {
              color: new this.$echarts.graphic.LinearGradient(0, 0, 0, 1, [
                { offset: 0, color: "rgba(226, 247, 248, 0.7)" },
                { offset: 1, color: "#FFFFFF" },
              ]),
              global: false,
            },
            emphasis: {
              itemStyle: {
                color: "#ffffff",
                borderColor: "#4FCFD2",
                borderWidth: 2.5,
              },
            },
          },
        ],
      };
      this.myChart.setOption(option);
    },
  },
};
</script>

<style scoped lang="scss">
.data-change-trend {
  width: 100%;
  height: 100%;
  border-radius: 8px;
  background-color: #ffffff;
  padding: 16px;
  .title {
    display: flex;
    justify-content: space-between;
    .update-time {
      display: flex;
      align-items: center;
      justify-content: center;
      font-weight: 400;
      font-size: 14px;
      color: #191919;
      &-icon {
        width: 16px;
        height: 16px;
        margin-right: 8px;
      }
      &-title {
        color: #00000073;
        margin-right: 15px;
      }
    }
  }
  #trendCharts {
    width: 100%;
    height: calc(100% - 24px);
    ::v-deep .name {
      font-weight: 400;
      font-size: 12px;
      color: rgba(0, 0, 0, 0.65);
      margin-bottom: 12px;
    }
    ::v-deep .data {
      margin-top: 0;
      display: flex;
      align-items: center;
      .circle {
        width: 6px;
        height: 6px;
        border-radius: 50%;
        display: inline-block;
        margin-right: 8px;
      }
      .title {
        font-weight: 400;
        font-size: 12px;
        color: #000000a6;
        width: 48px;
        margin-right: 35px;
      }
      .num {
        font-family: PingFangSC-Medium;
        font-weight: 500;
        font-size: 12px;
        color: #000000a6;
      }
    }
  }
}
</style>
