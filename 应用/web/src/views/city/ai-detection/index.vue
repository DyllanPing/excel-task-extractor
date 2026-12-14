<template>
  <div class="ai-detection">
    <div class="left-content">
      <div class="left-top">
        <ReportStatistic class="report-statistic"   :date-type="dateType" />
        <DataChangeTrend
          class="data-change-trend"
          @date-type-change="onDateTypeChange"
          @algorithm-options-change="onAlgorithmOptionsChange"
        />
      </div>
      <AlgorithmAlarmDetail
        class="algorithm-alarm-detail"
        :date-type="dateType"
        :algorithm-options="algorithmOptions"
      />
    </div>
    <div class="right-content">
      <DeviceAlarmRanking
        class="device-alarm-ranking"
        :date-type="dateType"
      />
      <AlgorithmTypeAnalysis
        class="algorithm-type-analysis"
        :date-type="dateType"
      />
    </div>
  </div>
</template>

<script>
import ReportStatistic from './components/report-statistic'
import DataChangeTrend from './components/data-change-trend'
import AlgorithmAlarmDetail from './components/algorithm-alarm-detail'
import DeviceAlarmRanking from './components/device-alarm-ranking'
import AlgorithmTypeAnalysis from './components/algorithm-type-analysis'

export default {
  name: 'AdminAiDetection',
  components: {
    ReportStatistic,
    DataChangeTrend,
    AlgorithmAlarmDetail,
    DeviceAlarmRanking,
    AlgorithmTypeAnalysis,
  },
  data() {
    return {
      dateType: 'day',
      algorithmOptions: [],
    }
  },
  methods: {
    onDateTypeChange(value) {
      this.dateType = value
    },
    onAlgorithmOptionsChange(options) {
      console.log("options", options);
      
      if (options.length) {
        this.algorithmOptions = options
      }
    },
  },
}
</script>

<style scoped lang="scss">
.ai-detection {
  width: 100%;
  height: 100%;
  display: flex;
  gap: 16px;

  .left-content {
    flex: 1;
    height: 100%;
    display: flex;
    flex-direction: column;
    gap: 16px;
    min-width: 0;

    .left-top {
      display: flex;
      flex-direction: column;
      gap: 16px;
      height: 55%;

      .report-statistic{
        height: 126px;
      }
      .data-change-trend {
        flex: 1;
        height: 100%;
        min-width: 0;
      }
    }

    .algorithm-alarm-detail {
      flex: 1;
      min-height: 0;
    }
  }

  .right-content {
    width: 700px;
    height: 100%;
    display: flex;
    flex-direction: column;
    gap: 16px;
    flex-shrink: 0;

    .device-alarm-ranking {
      height: 55%;
      flex-shrink: 0;
    }

    .algorithm-type-analysis {
      flex: 1;
      min-height: 0;
    }
  }
}
</style>
