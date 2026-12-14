<template>
  <div class="algorithm-type-analysis">
    <vbw-title title="算法类型分析" />
    <div class="content">
      <div class="chart-area">
        <div class="chart-info">
          <div
            ref="pieChart"
            class="pie-chart"
          />
        </div>
      </div>
      <div class="type-list">
        <template v-if="typeList.length">
          <div
            v-for="(item, index) in typeList"
            :key="`${item.algorithmName}-${index}`"
            class="type-item"
          >
            <div class="type-item-left">
              <div
                class="circle"
                :style="getLegendStyle(item, index)"
              />
              <div class="name">{{ item.algorithmName }}</div>
            </div>
            <div class="type-item-right">
              <div class="num">{{ item.alarmCount }}</div>
              <!-- 百分比 -->
              <div class="percent">{{ item.percent }}%</div>
            </div>
            <!-- 百分比 -->
          </div>
        </template>
        <vbw-empty
          v-else
          v-loading="loading"
          class="empty"
        />
      </div>
    </div>
  </div>
</template>

<script>
import { getAlgorithmTypeAnalysis } from '@/api/admin/ai-detection'
import { getAlgorithmColor, getAlgorithmName } from '@/utils/ai-detection'

export default {
  name: 'AlgorithmTypeAnalysis',
  props: {
    dateType: {
      type: String,
      default: 'day',
    },
  },
  data() {
    return {
      loading: false,
      myChart: null,
      typeList: [],
    }
  },
  watch: {
    dateType() {
      this.fetchData()
    },
  },
  mounted() {
    this.fetchData()
    window.addEventListener('resize', this.handleResize)
  },
  beforeDestroy() {
    window.removeEventListener('resize', this.handleResize)
    if (this.myChart) {
      this.myChart.dispose()
      this.myChart = null
    }
  },
  methods: {
    fetchData() {
      this.loading = true

      getAlgorithmTypeAnalysis({ dimension: this.dateType })
        .then((res) => {
          const list = (res.data || []).map((item) => ({
            ...item,
            algorithmName: getAlgorithmName(item),
          }))
          const total = list.reduce((sum, item) => sum + (item.alarmCount || 0), 0)
          this.typeList = list.map((item) => ({
            ...item,
            percent: total > 0 ? ((item.alarmCount || 0) / total * 100).toFixed(1) : 0,
          }))
          this.$nextTick(() => {
            this.renderChart()
          })
        })
        .catch(() => {
          this.typeList = []
        })
        .finally(() => {
          this.loading = false
        })
    },
    getLegendStyle(item, index) {
      return {
        background: getAlgorithmColor(item, index),
      }
    },
    getPieSeriesData() {
      return this.typeList.map((item, index) => {
        return {
          name: item.algorithmName,
          value: item.alarmCount,
          percent: item.percent,
          itemStyle: {
            color: getAlgorithmColor(item, index),
          },
        }
      })
    },
    getPieOption() {
      return {
        tooltip: {
          trigger: 'item',
          padding: [8, 12],
          formatter: (params) => {
            if (!params) return ''
            return `<div style="font-size: 12px; color: rgba(0, 0, 0, 0.65); margin-bottom: 4px;">${params.name}</div>
              <div style="font-size: 12px; color: #000000a6;">报警数：${params.value}</div>
              <div style="font-size: 12px; color: #00000073;">占比：${params.data.percent}%</div>`
          },
        },
        series: [
          {
            type: 'pie',
            radius: ['80%', '100%'],
            center: ['50%', '50%'],
            avoidLabelOverlap: false,
            label: { show: false },
            emphasis: { disabled: true },
            labelLine: { show: false },
            data: this.getPieSeriesData(),
          },
        ],
      }
    },
    renderChart() {
      if (!this.$refs.pieChart || !this.typeList.length) {
        return
      }
      if (!this.myChart) {
        this.myChart = this.$echarts.init(this.$refs.pieChart)
      }
      this.myChart.setOption(this.getPieOption(), true)
    },
    handleResize() {
      if (!this.myChart || !this.typeList.length) {
        return
      }
      this.myChart.resize()
    },
  },
}
</script>

<style scoped lang="scss">
.algorithm-type-analysis {
  width: 100%;
  height: 100%;
  padding: 16px;
  background: #fff;
  border-radius: 4px;
  display: flex;
  flex-direction: column;

  .content {
    flex: 1;
    min-height: 0;
    display: flex;
    align-items: center;
    margin-top: 12px;

    .chart-area {
      flex-shrink: 0;
      margin-left: 8px;

      .chart-info {
        width: 200px;
        height: 200px;
        background-image: url('~@/assets/images/admin/home/pie_background.png');
        background-size: 100% 100%;
        position: relative;
        display: flex;
        align-items: center;
        justify-content: center;
        flex-direction: column;

        .pie-chart {
          width: 180px;
          height: 180px;
          position: absolute;
          top: 10px;
          left: 10px;
        }
      }
    }

    .type-list {
      flex: 1;
      min-width: 0;
      min-height: 0;
      margin-left: 24px;
      padding: 18px 12px 18px 16px;
      max-height: 280px;
      overflow-x: hidden;
      overflow-y: auto;
      background: #f2f5f9;
      border-radius: 8px;

      &::-webkit-scrollbar {
        width: 4px;
      }

      &::-webkit-scrollbar-thumb {
        background-color: rgba(0, 0, 0, 0.15);
        border-radius: 2px;
      }

      .type-item {
        width: 100%;
        display: flex;
        margin-bottom: 14px;
        justify-content: space-between;

        &:last-child {
          margin-bottom: 0;
        }

        &-left {
          display: flex;
          align-items: center;
          min-width: 0;

          .circle {
            width: 12px;
            height: 12px;
            border-radius: 50%;
            margin-right: 8px;
            flex-shrink: 0;
          }

          .name {
            font-size: 14px;
            color: #000000a6;
            overflow: hidden;
            text-overflow: ellipsis;
            white-space: nowrap;
          }
        }

        &-right {
          display: flex;
          align-items: center;
          flex-shrink: 0;
          margin-left: 12px;

          .num {
            font-family: DINAlternate-Bold, serif;
            font-weight: 700;
            font-size: 20px;
            color: #000000d9;
            margin-right: 16px;
          }

          .percent {
            font-weight: 500;
            font-size: 16px;
            color: #1848b9a6;
            font-family: DINAlternate-Bold, serif;
          }
        }
      }

      .empty {
        height: 200px;
      }
    }
  }
}
</style>
