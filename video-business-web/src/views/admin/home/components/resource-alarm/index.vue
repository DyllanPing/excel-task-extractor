<!--
 - @author changzhu
 - @time 2024/8/27
 - @description 资源数据、今日告警数据
-->
<template>
  <div class="resource-alarm">
    <!--  资源数据  -->
    <div class="resource-data">
      <vbw-title title="资源数据" />
      <!--  总用户量  -->
      <div class="resource-data-item">
        <img
          src="@/assets/images/admin/home/user_icon.png"
          alt="用户总量"
          class="icon"
        />
        <div class="text">
          <div class="text-title">总用户量</div>
          <comp-count-to
            :count="userCount"
            class="text-num"
          />
        </div>
      </div>
      <!--  总资源包量  -->
      <div class="resource-data-item">
        <img
          src="@/assets/images/admin/home/resource_icon.png"
          alt="总资源包量"
          class="icon"
        />
        <div class="text">
          <div class="text-title">总资源包量</div>
          <comp-count-to
            :count="resourceCount"
            class="text-num"
          />
        </div>
      </div>
    </div>
    <div class="today-alarm-data">
      <vbw-title title="今日告警数据" />
      <div class="alarm">
        <!--  环形图   -->
        <div class="alarm-info">
          <div
            id="pieCharts"
            ref="pieCharts"
          />
          <div class="alarm-info-total">
            {{ total }}
          </div>
          <div class="alarm-info-title">今日告警</div>
        </div>
        <!--  告警数据列表   -->
        <vue-seamless-scroll
          :data="todayCount"
          :class-option="defaultOption"
          class="alarm-list"
        >
          <div v-if="!isEmpty">
            <div
              v-for="(item, index) in todayCount"
              :key="index"
              class="alarm-item"
            >
              <div class="alarm-item-left">
                <div
                  class="circle"
                  :style="{ 'background-color': alarmColor[index] }"
                />
                <div class="name">
                  {{ item.alarmName }}
                </div>
              </div>
              <div class="alarm-item-right">
                <div class="num">
                  {{ item.alarmCount }}
                </div>
                <div class="rate">{{( Number(item.alarmRate) * 100).toFixed(0) }}%</div>
              </div>
            </div>
          </div>
          <vbw-empty
            v-else
            class="empty"
          />
        </vue-seamless-scroll>
      </div>
    </div>
  </div>
</template>

<script>
import { todayAlarmCount, resourceInfo } from "@/api/admin/home";
import VueSeamlessScroll from "vue-seamless-scroll";
import CompCountTo from "@/views/admin/home/components/comp-count-to/index.vue";
export default {
  name: "ResourceAlarm",
  components: {
    VueSeamlessScroll,
    CompCountTo,
  },
  data() {
    return {
      // 存储echarts实例
      myChart: null,
      // 今日预警数据
      todayCount: [],
      // 设置颜色范围
      colorBar: [
        "#F72A11",
        "#F72B11",
        "#FB4710",
        "#F99411",
        "#F99611",
        "#F5BD12",
        "#E6D410",
        "#CFDA0A",
        "#B8DF04",
        "#7BE60A",
        "#27EC1E",
        "#08EA49",
        "#03E57E",
        "#04DEB4",
        "#12D8DC",
        "#1FCFFF",
        "#24A5FF",
        "#2B74FF",
        "#4647FD",
        "#731EFA",
      ],
      // 预警颜色
      alarmColor: [],
      // 总资源包量
      resourceCount: 0,
      // 总用户量
      userCount: 0,
      // 今日告警总数
      total: 0,
      // 无缝滚动组件配置项
      defaultOption: {
        step: 0.3,
        hoverStop: true,
        direction: 1,
        openWatch: true,
        limitMoveNum: 6,
      },
      // 数据是否为空
      isEmpty: false,
    };
  },
  mounted() {
    // 获取资源数据
    this.getResourceInfo();
    // 获取今日告警数据
    this.getTodayAlarm();
  },
  methods: {
    /**
     * 获取资源数据
     */
    getResourceInfo() {
      resourceInfo().then((res) => {
        this.resourceCount = res.data.resourceCount;
        this.userCount = res.data.userCount;
      });
    },
    /**
     * 数组均匀间隔取值
     * @param array 数组
     * @param n 取值数目
     * @returns {*[]|*}
     */
    uniformSample(array, n) {
      const length = array.length;
      if (n >= length) {
        return array.slice(); // 如果 n 大于等于数组长度或小于等于0，则返回整个数组的副本
      }
      const step = Math.max(length / n, 1); // 计算步长
      const result = [];
      for (let i = 0; i < n; i++) {
        result.push(array[Math.floor(i * step)]);
      }
      return result;
    },
    /**
     * 获取今日告警数据
     */
    getTodayAlarm() {
      todayAlarmCount().then((res) => {
        this.todayCount = res.data;
        this.isEmpty = !this.todayCount.length;
        this.total = res.data[0].alarmTotal;
        this.getEcharts();
      });
    },
    /**
     * 绘制echarts-环形图
     */
    getEcharts() {
      this.alarmColor = this.uniformSample(
        this.colorBar,
        this.todayCount.length
      );
      this.myChart = this.$echarts.init(this.$refs.pieCharts);
      const option = {
        series: [
          {
            type: "pie",
            radius: ["88%", "100%"],
            avoidLabelOverlap: false,
            label: {
              show: false,
              position: "center",
            },
            emphasis: {
              disabled: true,
            },
            labelLine: {
              show: false,
            },
            data: this.todayCount.map((item, index) => ({
              value: item.alarmCount,
              itemStyle: {
                color: this.alarmColor[index],
              },
            })),
          },
        ],
      };
      this.myChart.setOption(option);
    },
  },
};
</script>

<style scoped lang="scss">
.resource-alarm {
  display: flex;
  .resource-data {
    width: 330px;
    height: 100%;
    border-radius: 8px;
    background-color: #fff;
    padding: 16px;
    margin-right: 16px;
    &-item {
      margin-top: 18px;
      width: 298px;
      height: 124px;
      background-image: linear-gradient(241deg, #dfebf8 0%, #ffffff 100%);
      border-radius: 8px;
      display: flex;
      align-items: center;
      .icon {
        margin-left: 24px;
        width: 90px;
        height: 90px;
      }
      .text {
        margin-left: 18px;
        &-title {
          font-weight: 400;
          font-size: 18px;
          color: #000000a6;
          margin-bottom: 8px;
        }
        &-num {
          font-family: DINAlternate-Bold;
          font-weight: 700;
          font-size: 32px;
          color: #1848b9;
        }
      }
    }
  }
  .today-alarm-data {
    width: 480px;
    height: 100%;
    border-radius: 8px;
    background-color: #fff;
    padding: 16px 0 0 16px;
    .alarm {
      display: flex;
      align-items: center;
      padding-top: 12px;
      &-info {
        margin-left: 8px;
        width: 200px;
        height: 200px;
        background-image: url("~@/assets/images/admin/home/pie_background.png");
        background-size: 100% 100%;
        position: relative;
        display: flex;
        align-items: center;
        justify-content: center;
        flex-direction: column;
        #pieCharts {
          width: 180px;
          height: 180px;
          position: absolute;
          top: 10px;
          left: 10px;
        }
        &-total {
          font-family: DINAlternate-Bold;
          font-weight: 700;
          font-size: 40px;
          color: #1848b9;
          margin-bottom: 6px;
          text-align: center;
        }
        &-title {
          font-family: PingFangSC-Medium;
          font-weight: 500;
          font-size: 16px;
          color: #000000a6;
        }
      }
      &-list {
        margin-left: 24px;
        padding: 18px 16px;
        width: 215px;
        height: 260px;
        overflow: hidden;
        background: #f2f5f9;
        border-radius: 8px;
        .alarm-item {
          width: 100%;
          display: flex;
          margin-bottom: 14px;
          justify-content: space-between;
          &-left {
            display: flex;
            align-items: center;
            .circle {
              width: 12px;
              height: 12px;
              border-radius: 50%;
              margin-right: 8px;
            }
            .name {
              font-weight: 400;
              font-size: 14px;
              color: #000000a6;
            }
          }
          &-right {
            display: flex;
            align-items: center;
            .num {
              font-family: DINAlternate-Bold;
              font-weight: 700;
              font-size: 20px;
              color: #000000d9;
              margin-right: 8px;
            }
            .rate {
              font-family: PingFangSC-Medium;
              font-weight: 500;
              font-size: 14px;
              color: #1848b9a6;
            }
          }
        }
        .empty {
          margin: 20px 0 0 35px;
          width: 112px;
          height: 150px;
          background: none;
          ::v-deep .vbw-empty-icon {
            height: 120px;
            width: 120px;
          }
        }
      }
      ::-webkit-scrollbar {
        width: 4px;
      }
    }
  }
}
</style>
