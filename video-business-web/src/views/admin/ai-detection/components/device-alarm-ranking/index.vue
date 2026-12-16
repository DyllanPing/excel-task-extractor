<template>
  <div class="device-alarm-ranking">
    <vbw-title title="设备报警排行 (TOP10)" />
    <div class="content">
      <div
        v-if="rankList.length"
        ref="rankChart"
        class="rank-chart"
      />
      <vbw-empty
        v-else
        v-loading="loading"
        class="empty"
      />
    </div>
  </div>
</template>

<script>
import { getDeviceAlarmRanking } from '@/api/admin/ai-detection'

export default {
  name: 'DeviceAlarmRanking',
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
      rankList: [],
    }
  },
  watch: {
    dateType() {
      this.fetchData()
    },
  },
  mounted() {
    this.fetchData()
  },
  beforeDestroy() {
    this.disposeChart()
  },
  methods: {
    fetchData() {
      this.loading = true

      getDeviceAlarmRanking({ dimension: this.dateType })
        .then((res) => {
          const list = (res.data || []).slice(0, 10)
          this.rankList = list.map((item) => ({
            ...item,
            deviceName: item.equipmentName,
          }))
          this.$nextTick(() => {
            this.renderChart()
          })
        })
        .catch(() => {
          this.rankList = []
          this.disposeChart()
        })
        .finally(() => {
          this.loading = false
        })
    },
    getAxisMax() {
      const maxValue = Math.max(...this.rankList.map((item) => item.alarmCount || 0), 0)
      return Math.ceil(maxValue / 50) * 50 || 450
    },
    renderChart() {
      if (!this.$refs.rankChart || !this.rankList.length) {
        return
      }

      if (this.myChart) {
        this.myChart.dispose()
      }

      const axisMax = this.getAxisMax()
      const deviceNames = this.rankList.map((item) => item.deviceName)
      const alarmCounts = this.rankList.map((item) => item.alarmCount)

      this.myChart = this.$echarts.init(this.$refs.rankChart)
      this.myChart.setOption({
        grid: {
          left: 8,
          right: 16,
          top: 8,
          bottom: 24,
          containLabel: true,
        },
        tooltip: {
          trigger: 'axis',
          axisPointer: {
            type: 'none',
          },
          padding: [8, 12],
          formatter: (params) => {
            const item = params[0]
            if (!item) {
              return ''
            }
            return `<div class="tooltip-name">${item.name}</div>
              <div class="tooltip-data">报警数：${item.value}</div>`
          },
        },
        xAxis: {
          type: 'value',
          min: 0,
          max: axisMax,
          // interval: 50,
          axisLine: {
            show: false,
          },
          axisTick: {
            show: false,
          },
          splitLine: {
            lineStyle: {
              type: 'dashed',
              color: '#E8E8E8',
            },
          },
          axisLabel: {
            color: '#00000073',
            fontSize: 12,
          },
        },
        yAxis: {
          type: 'category',
          inverse: true,
          data: deviceNames,
          axisLine: {
            show: false,
          },
          axisTick: {
            show: false,
          },
          axisLabel: {
            color: '#000000a6',
            fontSize: 12,
            width: 140,
            overflow: 'truncate',
          },
        },
        series: [
          {
            type: 'bar',
            data: alarmCounts,
            barWidth: 12,
            itemStyle: {
              borderRadius: [0, 2, 2, 0],
              color: new this.$echarts.graphic.LinearGradient(0, 0, 1, 0, [
                { offset: 0, color: '#ECF2FF' },
                { offset: 1, color: '#436FFF' },
              ]),
            },
          },
        ],
      })
    },
    disposeChart() {
      if (this.myChart) {
        this.myChart.dispose()
        this.myChart = null
      }
    },
    handleResize() {
      if (this.myChart) {
        this.myChart.resize()
      }
    },
  },
}
</script>

<style scoped lang="scss">
.device-alarm-ranking {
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
    margin-top: 12px;
    position: relative;

    .rank-chart {
      width: 100%;
      height: 100%;
      min-height: 200px;

      ::v-deep .tooltip-name {
        font-size: 12px;
        color: rgba(0, 0, 0, 0.65);
        margin-bottom: 4px;
      }

      ::v-deep .tooltip-data {
        font-size: 12px;
        color: #000000a6;
      }
    }

    .empty {
      height: 100%;
    }
  }
}
</style>