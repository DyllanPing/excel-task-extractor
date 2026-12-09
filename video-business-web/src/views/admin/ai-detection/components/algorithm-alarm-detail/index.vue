<template>
  <div class="algorithm-alarm-detail">
    <div class="header">
      <vbw-title title="算法报警明细" />
      <div class="filter-bar">
        <el-select
          v-model="formBinding.algorithmId"
          class="algorithm-select"
          placeholder="请选择算法类型"
          size="small"
          clearable
        >
          <el-option
            v-for="item in algorithmOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
        <el-date-picker
          v-model="formBinding.dateRange"
          type="daterange"
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          value-format="yyyy-MM-dd"
          size="small"
          clearable
        />
        <el-button
          size="small"
          @click="onReset"
        >
          重置
        </el-button>
        <el-button
          type="primary"
          size="small"
          @click="onSearch"
        >
          查询
        </el-button>
      </div>
    </div>
    <div class="content">
      <div
        v-if="tableData.length"
        class="table-wrap"
      >
        <el-table
          :data="tableData"
          height="100%"
          v-loading="loading"
          :header-cell-style="{ background: '#F2F5F9', color: '#000000a6' }"
        >
          <el-table-column
            prop="statDate"
            label="统计日期"
            min-width="120"
            align="center"
            show-overflow-tooltip
          />
          <el-table-column
            prop="totalAlarmCount"
            label="预警总量"
            min-width="90"
            align="center"
          />
          <el-table-column
            prop="deviceCount"
            label="触发设备数"
            min-width="90"
            align="center"
          />
          <el-table-column
            label="各算法报警数"
            min-width="180"
            align="center"
          >
            <template #default="{ row }">
              <div
                v-if="row.algorithmCounts && row.algorithmCounts.length"
                class="algorithm-counts"
              >
                <span
                  v-for="(item, index) in row.algorithmCounts"
                  :key="`${formatAlgorithmName(item)}-${index}`"
                  class="algorithm-count-item"
                >
                  {{ formatAlgorithmName(item) }}:{{ item.alarmCount || 0 }}
                </span>
              </div>
              <span v-else>-</span>
            </template>
          </el-table-column>
          <el-table-column
            prop="misreportCount"
            label="误报密度"
            min-width="80"
            align="center"
          />
          <el-table-column
            label="误报密度"
            min-width="80"
            align="center"
          >
            <template #default="{ row }">
              {{ row.misreportRate || '0%' }}
            </template>
          </el-table-column>
          <el-table-column
            label="环比"
            min-width="160"
            align="center"
          >
            <template #default="{ row }">
              <template v-if="row.compare">
                <div>{{ row.compare.totalAlarmRate || '0%' }}</div>
              </template>
              <template v-else>
                -
              </template>
            </template>
          </el-table-column>
        </el-table>
        <div class="pagination">
          <vbw-pagination
            :total="total"
            :page-num.sync="page.pageNum"
            :page-size.sync="page.pageSize"
            @change="onPageChange"
          />
        </div>
      </div>
      <vbw-empty
        v-else
        v-loading="loading"
        class="empty"
      />
    </div>
  </div>
</template>

<script>
import { getAlgorithmAlarmDetail } from '@/api/admin/ai-detection'
import { getAlgorithmColor, getAlgorithmName } from '@/utils/ai-detection'

export default {
  name: 'AlgorithmAlarmDetail',
  props: {
    dateType: {
      type: String,
      default: 'day',
    },
    algorithmOptions: {
      type: Array,
      default: () => [],
    },
  },
  data() {
    return {
      loading: false,
      formBinding: {
        algorithmId: '',
        dateRange: [],
      },
      searchForm: {
        algorithmId: '',
        dateRange: [],
      },
      page: {
        pageNum: 1,
        pageSize: 10,
      },
      tableData: [],
      total: 0,
    }
  },
  watch: {
    dateType() {
      this.onReset()
    },
  },
  created() {
    this.fetchTableData()
  },
  methods: {
    formatAlgorithmName(item) {
      return getAlgorithmName(item)
    },
    formatAlgorithmColor(item, index) {
      return getAlgorithmColor(item, index)
    },
    getQueryParams() {
      const params = {
        dimension: this.dateType,
        pageNum: this.page.pageNum,
        pageSize: this.page.pageSize,
      }
      if (this.searchForm.algorithmId !== '' && this.searchForm.algorithmId !== null && this.searchForm.algorithmId !== undefined) {
        params.algorithmId = this.searchForm.algorithmId
      }
      if (this.searchForm.dateRange?.length === 2) {
        delete params.dimension
        params.startDate = this.searchForm.dateRange[0]
        params.endDate = this.searchForm.dateRange[1]
      }
      return params
    },
    fetchTableData() {
      this.loading = true

      getAlgorithmAlarmDetail(this.getQueryParams())
        .then((res) => {
          this.tableData = res.data?.records || []
          this.total = res.data?.total || 0
        })
        .catch(() => {
          this.tableData = []
          this.total = 0
        })
        .finally(() => {
          this.loading = false
        })
    },
    onSearch() {
      this.page.pageNum = 1
      this.searchForm = {
        algorithmId: this.formBinding.algorithmId,
        dateRange: this.formBinding.dateRange ? [...this.formBinding.dateRange] : [],
      }
      this.fetchTableData()
    },
    onReset() {
      this.formBinding = {
        algorithmId: '',
        dateRange: [],
      }
      this.searchForm = {
        algorithmId: '',
        dateRange: [],
      }
      this.page.pageNum = 1
      this.fetchTableData()
    },
    onPageChange({ pageNum, pageSize }) {
      this.page.pageNum = pageNum
      this.page.pageSize = pageSize
      this.fetchTableData()
    },
  },
}
</script>

<style scoped lang="scss">
.algorithm-alarm-detail {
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
    gap: 16px;

    .filter-bar {
      display: flex;
      align-items: center;
      gap: 8px;
      flex-shrink: 0;

      ::v-deep {
        .el-date-editor {
          width: 260px;
        }
      }

      .algorithm-select {
        // width: 160px;
      }
    }
  }

  .content {
    flex: 1;
    min-height: 0;
    margin-top: 12px;

    .table-wrap {
      width: 100%;
      height: 100%;
      display: flex;
      flex-direction: column;

      ::v-deep .el-table {
        flex: 1;
        min-height: 0;

        th,
        td {
          padding: 8px 0;
        }
      }

      .algorithm-counts {
        display: flex;
        flex-wrap: wrap;
        justify-content: center;
        gap: 4px 8px;
        line-height: 20px;

        .algorithm-count-item {
          white-space: nowrap;
        }
      }

      .pagination {
        flex-shrink: 0;
        margin-top: 12px;
      }
    }

    .empty {
      height: 100%;
    }
  }
}
</style>
