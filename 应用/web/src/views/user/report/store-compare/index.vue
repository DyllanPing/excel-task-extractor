<template>
  <div class="rp-report-store-compare">
    <div class="rp-head">
      <h2>店铺对比报表</h2>
      <span class="rp-sub">{{ headSub }}</span>
    </div>

    <div class="rp-filters">
      <div class="rp-field">
        <span class="rp-label">门店</span>
        <report-store-select
          v-model="storeAId"
          :auto-select="false"
          placeholder="请选择门店 A"
          @loaded="onStoresLoaded"
          @change="onSelectChange"
        />
        <span class="rp-vs">VS</span>
        <report-store-select
          v-model="storeBId"
          :auto-select="false"
          placeholder="请选择门店 B"
          @loaded="onStoresLoaded"
          @change="onSelectChange"
        />
      </div>
      <div class="rp-field">
        <span class="rp-label">对比范围</span>
        <div class="rp-seg">
          <span class="rp-seg-item" :class="{ on: range === '31d' }" @click="switchRange('31d')">近31天</span>
          <span class="rp-seg-item" :class="{ on: range === 'month' }" @click="switchRange('month')">本月</span>
        </div>
        <report-date-picker v-model="endDate" placeholder="结束日期" @change="onDateChange" />
      </div>
      <div class="rp-filter-actions">
        <button class="rp-btn" @click="reset">重 置</button>
        <button class="rp-btn primary" @click="load">查 询</button>
      </div>
    </div>

    <div v-if="loading" class="rp-box rp-loading">加载中…</div>

    <div v-else-if="error" class="rp-box">
      <div class="rp-state">
        <i class="el-icon-warning-outline rp-state-icon" />
        <p>报表加载失败，请稍后重试</p>
        <button class="rp-btn mini" style="margin-top: 12px" @click="load">重试</button>
      </div>
    </div>

    <div v-else-if="forbidden" class="rp-box">
      <div class="rp-state">
        <i class="el-icon-lock rp-state-icon" />
        <p>{{ data.emptyReason || "无权限查看所选店铺的对比数据" }}</p>
      </div>
    </div>

    <div v-else-if="sameStore" class="rp-box">
      <div class="rp-state">
        <i class="el-icon-info rp-state-icon" />
        <p>请选择两家不同的店铺进行对比</p>
      </div>
    </div>

    <div v-else-if="!storeA || !storeB" class="rp-box">
      <div class="rp-state">
        <i class="el-icon-info rp-state-icon" />
        <p>至少需要两家店铺才能进行对比</p>
      </div>
    </div>

    <div v-else-if="!storeA.hasData && !storeB.hasData" class="rp-box">
      <vbw-empty :label="data.emptyReason || '所选区间内两家店铺均暂无数据'" />
    </div>

    <template v-else>
      <!-- 核心指标对比 -->
      <section class="rp-box rp-card">
        <div class="rp-card-head">
          <span class="rp-card-dot" />
          <h3>核心指标对比</h3>
          <div class="cmp-legend">
            <span class="cmp-legend-item"><i class="blue" />{{ storeAName }}</span>
            <span class="cmp-legend-item"><i class="orange" />{{ storeBName }}</span>
          </div>
        </div>

        <div class="cmp-ai">
          <div class="cmp-ai-head">
            <span class="cmp-ai-robot" v-html="ICON.robot" />
            <span class="cmp-ai-tag">AI</span>数据解读 · 核心指标对比
          </div>
          <div class="cmp-ai-text">{{ aiSummary }}</div>
        </div>

        <div class="cmp-rows">
          <div v-for="row in compareRows" :key="row.name" class="cmp-row">
            <div class="cmp-name">{{ row.name }}</div>
            <div class="cmp-side">
              <span class="cmp-store">{{ storeAName }}：{{ fmtNum(row.aValue) }}<em>{{ row.unit }}</em></span>
              <div class="cmp-track"><i class="blue" :style="{ width: `${row.aPct}%` }" /></div>
            </div>
            <div class="cmp-side">
              <span class="cmp-store">{{ storeBName }}：{{ fmtNum(row.bValue) }}<em>{{ row.unit }}</em></span>
              <div class="cmp-track"><i class="orange" :style="{ width: `${row.bPct}%` }" /></div>
            </div>
            <span
              class="cmp-delta"
              :class="row.leadSide === 'A' ? 'blue' : row.leadSide === 'B' ? 'orange' : ''"
            >{{ row.leadText }}</span>
          </div>
        </div>
      </section>

      <!-- 指标详情 -->
      <section class="rp-box rp-card">
        <div class="rp-card-head">
          <span class="rp-card-dot" />
          <h3>指标详情</h3>
          <span class="rp-card-note">{{ data.startDate }} ~ {{ data.endDate }} · 共 {{ fmtNum(data.days) }} 天</span>
        </div>
        <table class="rp-table">
          <thead>
            <tr>
              <th>指标</th>
              <th>{{ storeAName }}</th>
              <th>{{ storeBName }}</th>
              <th>差值（A - B）</th>
              <th>占优</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="row in rows" :key="row.name">
              <td>{{ row.name }}</td>
              <td><b>{{ fmtNum(valueA(row)) }}</b> {{ row.unit }}</td>
              <td><b>{{ fmtNum(valueB(row)) }}</b> {{ row.unit }}</td>
              <td :class="diffClass(row)">{{ fmtDiff(rowDiff(row), row.unit) }}</td>
              <td>
                <span v-if="betterOf(row)" class="rp-tag" :class="betterOf(row) === 'A' ? 'blue' : 'orange'">
                  {{ betterOf(row) === 'A' ? storeAName : storeBName }}
                </span>
                <span v-else class="rp-trend-flat">持平</span>
              </td>
            </tr>
          </tbody>
        </table>
        <report-analysis
          v-if="data.analysis && data.analysis.length"
          class="cmp-analysis"
          :list="data.analysis"
        />
      </section>
    </template>
  </div>
</template>

<script>
import { getReportStoreCompare } from "@/api/user/report";
import { fmtNum, fmtPct, fmtDiff, formatDate, scoreTagClass } from "../utils";
import ReportAnalysis from "../components/report-analysis.vue";
import ReportDatePicker from "../components/report-date-picker.vue";
import ReportStoreSelect from "../components/store-select.vue";
import {
  getReportFilters,
  saveReportFilters,
  resolveReportDate,
  rememberReportDate,
  pickAvailableStore,
  getCachedStoreList,
} from "../filter-cache";

const ICON = {
  robot: '<svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><rect x="4.5" y="8" width="15" height="11" rx="3.6"/><path d="M12 8V5.4"/><circle cx="12" cy="3.7" r="1.3"/><circle cx="9.2" cy="13" r="1.05" fill="currentColor" stroke="none"/><circle cx="14.8" cy="13" r="1.05" fill="currentColor" stroke="none"/><path d="M9.6 16.1h4.8"/><path d="M2.6 11.6v3.4M21.4 11.6v3.4"/></svg>',
};

export default {
  name: "ReportStoreCompare",
  components: {
    ReportAnalysis,
    ReportDatePicker,
    ReportStoreSelect,
  },
  data() {
    const filters = getReportFilters();
    return {
      // 先用缓存门店列表回显，避免切页时下拉先展示默认门店
      stores: getCachedStoreList(),
      storeAId: filters.storeAId || "",
      storeBId: filters.storeBId || "",
      range: filters.range || "31d",
      endDate: filters.endDate || resolveReportDate("day"),
      loading: false,
      error: false,
      data: {},
      ICON,
    };
  },
  computed: {
    storeA() {
      return this.data.storeA || null;
    },
    storeB() {
      return this.data.storeB || null;
    },
    storeAName() {
      return (this.storeA && this.storeA.storeName) || "店铺 A";
    },
    storeBName() {
      return (this.storeB && this.storeB.storeName) || "店铺 B";
    },
    forbidden() {
      return !!this.data.forbidden;
    },
    sameStore() {
      return !!this.storeAId && this.storeAId === this.storeBId;
    },
    rows() {
      return (this.data && this.data.rows) || [];
    },
    headSub() {
      if (!this.storeA || !this.storeB) return "两家店铺同一区间的客流、告警与健康度对比";
      return `${this.storeAName} VS ${this.storeBName} · ${this.data.startDate} ~ ${this.data.endDate} · 同一区间可比`;
    },
    compareRows() {
      return this.rows
        .filter((row) => this.valueA(row) !== null && this.valueA(row) !== undefined)
        .map((row) => {
          const a = Number(this.valueA(row)) || 0;
          const b = Number(this.valueB(row)) || 0;
          const isPct = row.unit === "%";
          const max = Math.max(a, b);
          const pct = (value) => {
            if (isPct) return Math.max(0, Math.min(100, value));
            return max > 0 ? Math.max(2, Math.round((value * 100) / max)) : 0;
          };
          const diff = this.rowDiff(row);
          let leadText = "持平";
          let leadSide = "";
          if (diff !== null && diff !== 0 && (row.better === "high" || row.better === "low")) {
            const aBetter = row.better === "high" ? diff > 0 : diff < 0;
            leadSide = aBetter ? "A" : "B";
            const unit = row.unit === "%" ? "%" : row.unit || "";
            leadText = `${leadSide === "A" ? this.storeAName : this.storeBName}领先·${fmtNum(Math.abs(diff))}${unit}`;
          }
          return {
            name: row.name,
            unit: row.unit === "%" ? "%" : "",
            aValue: this.valueA(row),
            bValue: this.valueB(row),
            aPct: pct(a),
            bPct: pct(b),
            leadText,
            leadSide,
          };
        });
    },
    aiSummary() {
      const first = (this.data.analysis || []).find((item) => item && item.text);
      if (first) return first.text;
      if (!this.storeA || !this.storeB) return "";
      const a = Number(this.storeA.inflowTotal) || 0;
      const b = Number(this.storeB.inflowTotal) || 0;
      const diff = Math.abs(a - b);
      const flowText = diff === 0
        ? "两家店铺累计进入人次持平"
        : `${a > b ? this.storeAName : this.storeBName} 多 ${fmtNum(diff)} 人次`;
      return `${this.storeAName} 区间累计进入 ${fmtNum(a)} 人次，${this.storeBName} 累计进入 ${fmtNum(b)} 人次，${flowText}；综合评分 ${fmtNum(this.storeA.totalScore)} 分 vs ${fmtNum(this.storeB.totalScore)} 分。`;
    },
  },
  watch: {
    endDate(val) {
      if (!val) return;
      saveReportFilters({ endDate: val });
      rememberReportDate(val);
    },
  },
  created() {
    // 有缓存对比门店时直接用选中门店发起请求，不再等待门店列表
    if (this.storeAId && this.storeBId && this.storeAId !== this.storeBId) {
      this.load();
    }
  },
  methods: {
    fmtNum,
    fmtPct,
    fmtDiff,
    scoreTone(grade) {
      return scoreTagClass(grade);
    },
    onStoresLoaded(list) {
      this.stores = list || [];
      if (!this.stores.length) {
        this.error = true;
        return;
      }
      const prevA = this.storeAId;
      const prevB = this.storeBId;
      this.storeAId = pickAvailableStore(prevA, this.stores, 0);
      this.storeBId = pickAvailableStore(prevB, this.stores, 1);
      if (this.storeBId === this.storeAId && this.stores.length > 1) {
        const other = this.stores.find((item) => item.id !== this.storeAId);
        this.storeBId = other ? other.id : "";
      }
      saveReportFilters({ storeAId: this.storeAId, storeBId: this.storeBId });
      // 仅当缓存对比门店失效被替换时才重新请求
      if (this.storeAId !== prevA || this.storeBId !== prevB) {
        this.load();
      }
    },
    calcStartDate() {
      const date = new Date(this.endDate);
      if (this.range === "month") {
        return formatDate(new Date(date.getFullYear(), date.getMonth(), 1));
      }
      date.setDate(date.getDate() - 30);
      return formatDate(date);
    },
    switchRange(range) {
      if (range !== this.range) {
        this.range = range;
        saveReportFilters({ range });
        this.load();
      }
    },
    onSelectChange() {
      saveReportFilters({ storeAId: this.storeAId, storeBId: this.storeBId });
      this.load();
    },
    onDateChange() {
      saveReportFilters({ endDate: this.endDate });
      rememberReportDate(this.endDate);
      this.load();
    },
    reset() {
      this.range = "31d";
      this.endDate = formatDate(new Date());
      if (this.stores[0]) this.storeAId = this.stores[0].id;
      if (this.stores[1]) this.storeBId = this.stores[1].id;
      saveReportFilters({
        range: this.range,
        endDate: this.endDate,
        storeAId: this.storeAId,
        storeBId: this.storeBId,
      });
      rememberReportDate(this.endDate);
      this.load();
    },
    valueA(row) {
      if (row.aValue !== undefined) return row.aValue;
      return row.avalue;
    },
    valueB(row) {
      if (row.bValue !== undefined) return row.bValue;
      return row.bvalue;
    },
    rowDiff(row) {
      const aValue = this.valueA(row);
      const bValue = this.valueB(row);
      if (aValue === null || aValue === undefined) return null;
      if (bValue === null || bValue === undefined) return null;
      return aValue - bValue;
    },
    diffClass(row) {
      if (row.better !== "high" && row.better !== "low") return "";
      const diff = this.rowDiff(row);
      if (diff === null || diff === 0) return "rp-trend-flat";
      const isBetter = row.better === "high" ? diff > 0 : diff < 0;
      return isBetter ? "rp-trend-up" : "rp-trend-down";
    },
    betterOf(row) {
      const diff = this.rowDiff(row);
      if (diff === null || diff === 0) return "";
      if (row.better !== "high" && row.better !== "low") return "";
      const aBetter = row.better === "high" ? diff > 0 : diff < 0;
      return aBetter ? "A" : "B";
    },
    load() {
      if (!this.storeAId || !this.storeBId) return;
      if (this.storeAId === this.storeBId) {
        this.data = {};
        return;
      }
      this.loading = true;
      this.error = false;
      getReportStoreCompare({
        storeAId: this.storeAId,
        storeBId: this.storeBId,
        startDate: this.calcStartDate(),
        endDate: this.endDate,
      })
        .then((res) => {
          this.data = (res && res.data) || {};
        })
        .catch(() => {
          this.error = true;
          this.data = {};
        })
        .finally(() => {
          this.loading = false;
        });
    },
  },
};
</script>

<style scoped lang="scss">
.rp-filter-actions {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 10px;
}

.cmp-legend {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-left: auto;
  .cmp-legend-item {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    font-size: 12px;
    color: #595959;
    i {
      width: 8px;
      height: 8px;
      border-radius: 50%;
      &.blue {
        background: #2d68f6;
      }
      &.orange {
        background: #f59e0b;
      }
    }
  }
}

.cmp-ai {
  background: #f7f9fd;
  border-radius: 12px;
  padding: 13px 16px;
  margin-bottom: 22px;
  &-head {
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 12px;
    color: #8a9099;
  }
  &-robot {
    width: 26px;
    height: 26px;
    flex: 0 0 26px;
    border-radius: 8px;
    display: flex;
    align-items: center;
    justify-content: center;
    background: #eaf1ff;
    color: #2d68f6;
  }
  &-tag {
    padding: 0 6px;
    border-radius: 4px;
    background: #2d68f6;
    color: #fff;
    font-size: 10px;
    font-weight: 600;
    line-height: 16px;
  }
  &-text {
    margin-top: 8px;
    font-size: 13px;
    line-height: 1.8;
    color: #3a3f47;
  }
}

.cmp-rows {
  padding: 2px 4px;
}
.cmp-row {
  display: grid;
  grid-template-columns: 96px minmax(0, 1fr) minmax(0, 1fr) 150px;
  align-items: center;
  gap: 14px;
  padding: 13px 0;
  border-bottom: 1px dashed #eef0f4;
  &:last-child {
    border-bottom: none;
  }
}
.cmp-side {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}
.cmp-store {
  flex: 0 0 auto;
  font-size: 12px;
  color: #8a9099;
  white-space: nowrap;
  em {
    margin-left: 2px;
    font-style: normal;
  }
}
.cmp-name {
  font-size: 13px;
  color: #8a9099;
  white-space: nowrap;
}
.cmp-delta {
  justify-self: end;
  padding: 2px 10px;
  border: 1px solid #eef0f4;
  border-radius: 6px;
  background: #f7f8fa;
  font-size: 12px;
  color: #8a9099;
  white-space: nowrap;
  &.blue {
    border-color: #dbe7ff;
    background: #f0f5ff;
    color: #2d68f6;
  }
  &.orange {
    border-color: #fde7c2;
    background: #fff7ea;
    color: #b45309;
  }
}
.cmp-analysis {
  margin-top: 14px;
}
.cmp-val {
  flex: 0 0 auto;
  min-width: 56px;
  font-size: 15px;
  font-weight: 600;
  color: #1f2329;
  em {
    margin-left: 3px;
    font-style: normal;
    font-size: 12px;
    font-weight: 400;
    color: #8a9099;
  }
  &.blue {
    text-align: right;
  }
}
.cmp-track {
  flex: 1;
  height: 8px;
  border-radius: 999px;
  background: #f0f2f5;
  overflow: hidden;
  i {
    display: block;
    height: 100%;
    border-radius: 999px;
    &.blue {
      background: linear-gradient(90deg, #6f9bff 0%, #2d68f6 100%);
    }
    &.orange {
      background: linear-gradient(90deg, #f7b955 0%, #f59e0b 100%);
    }
  }
}


</style>
