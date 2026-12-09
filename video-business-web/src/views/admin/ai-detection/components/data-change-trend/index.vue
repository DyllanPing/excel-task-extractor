<template>
  <div class="data-change-trend">
    <div class="header">
      <vbw-title title="数据变化趋势" />
      <div class="btn-group">
        <div
          v-for="item in dateTypeOptions"
          :key="item.value"
          class="btn-item"
          :class="{ active: dateType === item.value }"
          @click="onDateTypeChange(item.value)"
        >
          {{ item.label }}
        </div>
      </div>
    </div>
    <div class="content">
      <div
        v-if="hasChartData"
        ref="trendChart"
        class="trend-chart"
      />
      <div
        v-if="!loading && !hasChartData"
        class="empty"
      >
        <vbw-empty class="empty-content" />
      </div>
    </div>
  </div>
</template>

<script>
import { getAiDataChangeTrend } from '@/api/admin/ai-detection'
import { ALGORITHM_ID_NAME_MAP, getAlgorithmColor, getAlgorithmName } from '@/utils/ai-detection'

const DATE_TYPE_OPTIONS = [
  { label: '日', value: 'day' },
  { label: '周', value: 'week' },
  { label: '月', value: 'month' },
  { label: '年', value: 'year' },
]

export default {
  name: 'AiDetectionDataChangeTrend',
  data() {
    return {
      myChart: null,
      loading: false,
      dateType: 'day',
      dateTypeOptions: DATE_TYPE_OPTIONS,
      chartData: {
        xaxis: [],
        series: [],
        unit: 'count',
      },
    }
  },
  computed: {
    hasChartData() {
      return Boolean(this.chartData.xaxis?.length && this.chartData.series?.length)
    },
    valueUnit() {
      return this.chartData.unit === 'count' ? '个' : ''
    },
  },
  mounted() {
    this.fetchData()
  },
  beforeDestroy() {
    this.disposeChart()
  },
  methods: {
    onDateTypeChange(value) {
      if (this.dateType === value) {
        return
      }
      this.dateType = value
      this.$emit('date-type-change', value)
      this.fetchData()
    },
    fetchData() {
      this.loading = true

      getAiDataChangeTrend({ dimension: this.dateType })
        .then((res) => {
          this.chartData = res.data || { xaxis: [], series: [], unit: 'count' }
          this.emitAlgorithmOptions()
          this.$nextTick(() => {
            this.renderChart()
          })
        })
        .catch(() => {
          this.chartData = { xaxis: [], series: [], unit: 'count' }
          this.emitAlgorithmOptions()
          this.disposeChart()
        })
        .finally(() => {
          this.loading = false
        })
    },
    buildChartSeries() {
      return (this.chartData.series || []).map((item, index) => {
        const algorithmName = getAlgorithmName(item)
        const color = getAlgorithmColor(item, index)
        return {
          name: algorithmName,
          type: 'line',
          smooth: true,
          data: item.data || [],
          symbol: 'circle',
          symbolSize: 8,
          itemStyle: {
            color,
            borderColor: '#FFFFFF',
            borderWidth: 2,
          },
          lineStyle: {
            color,
          },
          areaStyle: {
            color: new this.$echarts.graphic.LinearGradient(0, 0, 0, 1, [
              { offset: 0, color: this.hexToRgba(color, 0.25) },
              { offset: 1, color: '#FFFFFF' },
            ]),
            global: false,
          },
          emphasis: {
            itemStyle: {
              color: '#ffffff',
              borderColor: color,
              borderWidth: 2.5,
            },
          },
        }
      })
    },
    getAlgorithmId(item = {}) {
      const algorithmId = item.algorithmId ?? item.algorithmType ?? item.algoId ?? item.id
      if (algorithmId !== undefined && algorithmId !== null && algorithmId !== '') {
        return algorithmId
      }

      const algorithmName = getAlgorithmName(item)
      const matchedEntry = Object.entries(ALGORITHM_ID_NAME_MAP).find(([, name]) => name === algorithmName)
      return matchedEntry ? Number(matchedEntry[0]) : undefined
    },
    emitAlgorithmOptions() {
      const optionMap = new Map()
      const series = this.chartData.series || []

      series.forEach((item) => {
        const algorithmId = this.getAlgorithmId(item)
        if (algorithmId === undefined || algorithmId === null || algorithmId === '') {
          return
        }
        optionMap.set(algorithmId, {
          label: getAlgorithmName(item),
          value: algorithmId,
        })
      })

      this.$emit('algorithm-options-change', Array.from(optionMap.values()))
    },
    hexToRgba(hex, alpha) {
      const value = hex.replace('#', '')
      const r = parseInt(value.slice(0, 2), 16)
      const g = parseInt(value.slice(2, 4), 16)
      const b = parseInt(value.slice(4, 6), 16)
      return `rgba(${r}, ${g}, ${b}, ${alpha})`
    },
    formatXAxisLabel(value) {
      if (!value) {
        return value
      }
      if (/^\d{4}-\d{2}-\d{2}$/.test(value)) {
        return value.slice(5, 10)
      }
      return value
    },
    renderChart() {
      if (!this.$refs.trendChart || !this.hasChartData) {
        this.disposeChart()
        return
      }

      const xAxisData = this.chartData.xaxis || []
      const series = this.buildChartSeries()
      const valueUnit = this.valueUnit

      if (!this.myChart) {
        this.myChart = this.$echarts.init(this.$refs.trendChart)
      }

      this.myChart.setOption({
        grid: {
          left: 0,
          right: 0,
          bottom: 0,
          top: 48,
          containLabel: true,
        },
        legend: {
          data: series.map((item) => item.name),
          right: 0,
          top: 8,
          itemWidth: 8,
          itemHeight: 8,
          itemGap: 16,
          icon: 'circle',
          textStyle: {
            fontSize: 12,
            color: '#000000a6',
          },
        },
        tooltip: {
          trigger: 'axis',
          axisPointer: {
            type: 'line',
            lineStyle: {
              color: '#2D68F6',
              width: 1,
              type: 'dashed',
            },
          },
          padding: [12, 11, 19, 12],
          formatter: (params) => {
            return params
              .map((item, index) => {
                let html = ''
                if (index === 0) {
                  html += `<div class="name">${item.axisValue}</div>`
                }
                html += `<div class="data">
                  <div class="circle" style="background:${item.color};"></div>
                  <div class="title">${item.seriesName}</div>
                  <div class="num">${item.value}${valueUnit}</div>
                </div>`
                return html
              })
              .join('')
          },
        },
        xAxis: [
          {
            type: 'category',
            boundaryGap: ['0', '1%'],
            data: xAxisData,
            axisTick: {
              show: false,
            },
            axisLabel: {
              fontWeight: 400,
              fontSize: 12,
              color: '#000000a6',
              formatter: (value) => this.formatXAxisLabel(value),
            },
            axisLine: {
              lineStyle: {
                color: '#0000001a',
                width: 1,
                type: 'solid',
              },
            },
          },
        ],
        yAxis: [
          {
            type: 'value',
            splitLine: {
              show: true,
              lineStyle: {
                color: '#0000001a',
                type: [10, 5],
                dashOffset: 5,
              },
            },
            axisLabel: {
              fontWeight: 400,
              fontSize: 12,
              color: '#00000073',
            },
            min: 0,
            minInterval: 1,
          },
        ],
        series,
      }, true)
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
.data-change-trend {
  width: 100%;
  height: 100%;
  padding: 16px;
  background: #fff;
  border-radius: 4px;
  display: flex;
  flex-direction: column;

  .header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    flex-shrink: 0;
  }

  .btn-group {
    display: flex;
    align-items: center;
    padding: 2px;
    background: #f2f5f9;
    border-radius: 4px;

    .btn-item {
      min-width: 32px;
      padding: 4px 10px;
      font-size: 12px;
      line-height: 18px;
      color: #00000073;
      text-align: center;
      cursor: pointer;
      border-radius: 4px;
      transition: all 0.2s;

      &.active {
        color: #436fff;
        background: #ecf2ff;
      }
    }
  }

  .content {
    flex: 1;
    min-height: 0;
    margin-top: 12px;
    position: relative;

    .trend-chart {
      width: 100%;
      height: 100%;
      min-height: 200px;

      ::v-deep .name {
        font-weight: 400;
        font-size: 12px;
        color: rgba(0, 0, 0, 0.65);
        margin-bottom: 12px;
      }

      ::v-deep .data {
        display: flex;
        align-items: center;
        margin-top: 8px;

        .circle {
          width: 6px;
          height: 6px;
          border-radius: 50%;
          margin-right: 8px;
          flex-shrink: 0;
        }

        .title {
          font-weight: 400;
          font-size: 12px;
          color: #000000a6;
          margin-right: 24px;
        }

        .num {
          font-family: PingFangSC-Medium, serif;
          font-weight: 500;
          font-size: 12px;
          color: #000000a6;
        }
      }
    }

    .empty {
      height: 200px;
      width: 100%;

      .empty-content {
        ::v-deep .vbw-empty-icon {
          width: 200px;
          height: 200px;
        }
      }
    }
  }
}
</style>
