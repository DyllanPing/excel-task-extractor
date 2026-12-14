<template>
  <div class="report-statistic">
    <div class="header">
      <vbw-title title="AI算法报表统计" />
      <el-button
        type="primary"
        :loading="exportLoading"
        @click="onExport"
      >
        导出报表
      </el-button>
    </div>
    <div class="content">
      <img
        src="@/assets/images/ai-detection/waring-icon.png"
        alt="预警"
        class="warning-icon"
      />
      <div class="stat-list">
        <div
          v-for="item in statList"
          :key="item.key"
          class="stat-item"
        >
          <div class="stat-label">{{ item.label }}</div>
          <comp-count-to
            :count="statData[item.key]"
            class="stat-value"
          />
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import CompCountTo from '@/views/admin/home/components/comp-count-to/index.vue'
import { formatTime } from '@/utils/common'
import { getAiReportStatistic, exportAiReport } from '@/api/admin/ai-detection'

export default {
  name: 'ReportStatistic',
  components: {
    CompCountTo,
  },
  props: {
    dateType: {
      type: String,
      default: 'day',
    },
  },
  data() {
    return {
      exportLoading: false,
      statData: {
        todayCount: 0,
        weekCount: 0,
        monthCount: 0,
        yearCount: 0,
      },
      statList: [
        { key: 'todayCount', label: '今日预警数' },
        { key: 'weekCount', label: '本周预警数' },
        { key: 'monthCount', label: '本月预警数' },
        { key: 'yearCount', label: '本年预警数' },
      ],
    }
  },
  created() {
    this.fetchStatistic()
  },
  methods: {
    fetchStatistic() {
      getAiReportStatistic()
        .then((res) => {
          const data = res.data || {}
          // 只取 count 字段，忽略 YoY 百分比字段
          this.statData = {
            todayCount: data.todayCount ?? 0,
            weekCount: data.weekCount ?? 0,
            monthCount: data.monthCount ?? 0,
            yearCount: data.yearCount ?? 0,
          }
        })
        .catch(() => {})
    },
    onExport() {
      this.exportLoading = true
      exportAiReport({
        dimension: this.dateType ,
      })
        .then((blob) => {
          if (!(blob instanceof Blob)) {
            this.$message.error('导出失败，请稍后重试')
            return
          }
          const fileName = `AI算法报表_${formatTime(new Date(), 'yyyyMMdd_HHmmss')}.xlsx`
          const a = document.createElement('a')
          a.style.display = 'none'
          a.href = URL.createObjectURL(blob)
          a.download = fileName
          document.body.appendChild(a)
          a.click()
          URL.revokeObjectURL(a.href)
          document.body.removeChild(a)
          this.$message.success('导出成功')
        })
        .catch(() => {
          this.$message.error('导出失败，请稍后重试')
        })
        .finally(() => {
          this.exportLoading = false
        })
    },
  },
}
</script>

<style scoped lang="scss">
.report-statistic {
  width: 100%;
  height: 100%;
  padding: 10px 10px;
  background-image: url('~@/assets/images/ai-detection/report-statistic-bg.png');
  background-size: 100% 100%;
  border-radius: 4px;
  display: flex;
  flex-direction: column;

  .header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    flex-shrink: 0;
  }

  .content {
    flex: 1;
    min-height: 0;
    display: flex;
    align-items: center;
    padding: 0 16px;

    .warning-icon {
      width: 66px;
      height: 66px;
      flex-shrink: 0;
      margin-right: 24px;
    }

    .stat-list {
      flex: 1;
      display: flex;
      justify-content: space-between;
      align-items: center;
      min-width: 0;

      .stat-item {
        flex: 1;
        text-align: center;

        .stat-label {
          font-size: 16px;
          color: #000000a6;
          line-height: 22px;
        }

        .stat-value {
          margin-top: 12px;
          font-family: DINAlternate-Bold;
          font-weight: 700;
          font-size: 32px;
          color: #436fff;
          line-height: 40px;
        }
      }
    }
  }
}
</style>
