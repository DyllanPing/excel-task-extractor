<template>
  <div class="rp-report-holiday">
    <div class="rp-head">
      <h2>节假日 / 非节假日报表</h2>
      <span class="rp-sub">对比节假日与工作日的客流、告警表现</span>
    </div>

    <div class="rp-filters">
      <div class="rp-field">
        <span class="rp-label">门店</span>
        <report-store-select v-model="storeId" @loaded="onStores" />
      </div>
      <div class="rp-field">
        <span class="rp-label">年份</span>
        <div class="rp-seg">
          <span
            v-for="year in yearOptions"
            :key="year"
            class="rp-seg-item"
            :class="{ on: currentYear === year }"
            @click="switchYear(year)"
          >{{ year }}</span>
        </div>
      </div>
      <div class="rp-field">
        <span class="rp-label">口径</span>
        <div class="rp-seg">
          <span class="rp-seg-item" :class="{ on: view === 'holiday' }" @click="switchView('holiday')">节假日</span>
          <span class="rp-seg-item" :class="{ on: view === 'workday' }" @click="switchView('workday')">工作日</span>
        </div>
      </div>
      <div class="rp-filter-actions">
        <button class="rp-btn primary" @click="load">查 询</button>
      </div>
    </div>

    <div v-if="loading" class="rp-box rp-loading">加载中…</div>

    <div v-else-if="error" class="rp-box">
      <div class="rp-state">
        <i class="el-icon-warning-outline rp-state-icon" />
        <p>报表加载失败，请稍后重试</p>
        <button class="rp-btn mini" @click="load">重试</button>
      </div>
    </div>

    <div v-else-if="!data.hasData" class="rp-box">
      <vbw-empty :label="data.emptyReason || '暂无数据'" />
    </div>

    <template v-else>
      <div class="rp-box">
        <div class="rp-box-title">
          {{ data.storeName }} · {{ currentYear }} 年
          <span class="rp-title-note">节假日 {{ fmtNum(data.holidayDays) }} 天 · 工作日 {{ fmtNum(data.workDays) }} 天</span>
        </div>
        <p class="rp-lead">
          节假日日均进入 <b>{{ fmtNum(data.holidayDailyAvgInflow) }}</b> 人次，工作日日均 <b>{{ fmtNum(data.workdayDailyAvgInflow) }}</b> 人次，
          节假日较工作日 <b>{{ fmtPct(data.diffRate) }}</b>。
        </p>
        <div class="rp-stat-cards">
          <report-stat-card
            label="节假日日均"
            :value="fmtNum(data.holidayDailyAvgInflow)"
            unit="人次/天"
            :note="`共 ${fmtNum(data.holidayDays)} 天`"
            icon="节"
            tone="blue"
          />
          <report-stat-card
            label="工作日日均"
            :value="fmtNum(data.workdayDailyAvgInflow)"
            unit="人次/天"
            :note="`共 ${fmtNum(data.workDays)} 天`"
            icon="工"
            tone="teal"
          />
          <report-stat-card
            label="节假日较工作日"
            :value="fmtPct(data.diffRate)"
            :note="diffNote"
            icon="差"
            tone="orange"
          />
          <report-stat-card
            label="节假日告警日均"
            :value="fmtNum(data.holidayAlarmDailyAvg)"
            unit="条/天"
            :note="`工作日 ${fmtNum(data.workdayAlarmDailyAvg)} 条/天`"
            icon="警"
            tone="purple"
          />
        </div>
      </div>

      <div class="rp-box">
        <div class="rp-box-title">
          节假日 / 工作日分时客流
          <span class="rp-title-note">按小时日均进入人次</span>
        </div>
        <report-chart :option="chartOption" :height="320" />
      </div>

      <div class="rp-box">
        <div class="rp-box-title">
          节假日明细
          <span class="rp-title-note">较上年同节日日均 {{ fmtPct(data.compareYoY) }}</span>
        </div>
        <table v-if="festivals.length" class="rp-table">
          <thead>
            <tr>
              <th>节假日</th>
              <th>区间</th>
              <th>天数</th>
              <th>进入人次</th>
              <th>日均进入</th>
              <th>告警数</th>
              <th>较上年</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in festivals" :key="item.name">
              <td><b>{{ item.name }}</b></td>
              <td>{{ item.startDate }} ~ {{ item.endDate }}</td>
              <td>{{ fmtNum(item.days) }}</td>
              <td>{{ fmtNum(item.inflowTotal) }}</td>
              <td>{{ fmtNum(item.dailyAvgInflow) }}</td>
              <td>{{ fmtNum(item.alarmTotal) }}</td>
              <td :class="trendClass(item.yoyPct)">{{ fmtPct(item.yoyPct) }}</td>
            </tr>
          </tbody>
        </table>
        <div v-else class="rp-state" style="padding: 32px 0">本年度暂无节假日配置数据</div>
      </div>

      <div class="rp-box">
        <div class="rp-box-title">
          经营分析
          <span class="rp-title-note">智能解读即将上线</span>
        </div>
        <report-analysis :list="data.analysis" />
      </div>
    </template>
  </div>
</template>

<script>
import { getReportHoliday } from "@/api/user/report";
import { fmtNum, fmtPct, hourLabels } from "../utils";
import ReportStoreSelect from "../components/store-select.vue";
import ReportStatCard from "../components/stat-card.vue";
import ReportChart from "../components/report-chart.vue";
import { LINE_COLORS, baseLineOption, lineSeries } from "../chart-theme";
import ReportAnalysis from "../components/report-analysis.vue";
import {
  getReportFilters,
  saveReportFilters,
  resolveReportDate,
  rememberReportDate,
  pickAvailableStore,
} from "../filter-cache";

export default {
  name: "ReportHoliday",
  components: {
    ReportStoreSelect,
    ReportStatCard,
    ReportChart,
    ReportAnalysis,
  },
  data() {
    const filters = getReportFilters();
    const anchor = resolveReportDate("day");
    const anchorYear = parseInt(anchor.slice(0, 4), 10);
    const current = new Date().getFullYear();
    const cachedYear = Number(filters.year) || anchorYear || current;
    return {
      storeId: filters.storeId || "",
      stores: [],
      currentYear: cachedYear >= current - 2 && cachedYear <= current ? cachedYear : current,
      view: "holiday",
      loading: false,
      error: false,
      data: {},
    };
  },
  computed: {
    yearOptions() {
      const year = new Date().getFullYear();
      return [year - 2, year - 1, year];
    },
    festivals() {
      return (this.data && this.data.festivals) || [];
    },
    diffNote() {
      const rate = Number(this.data.diffRate);
      if (!isFinite(rate)) return "数据不足";
      return rate > 0 ? "节假日客流更强" : rate < 0 ? "节假日客流更弱" : "两者基本持平";
    },
    chartOption() {
      const categories = hourLabels();
      return {
        ...baseLineOption({
          categories,
          interval: 0,
          yName: "人次",
          legend: {
            data: ["节假日", "工作日"],
            right: 0,
            top: 0,
            itemWidth: 10,
            itemHeight: 10,
            textStyle: { color: "#8a9099", fontSize: 12 },
          },
        }),
        series: [
          lineSeries({
            name: "节假日",
            color: LINE_COLORS.blue,
            data: this.data.holidayHourlyInflow || [],
          }),
          lineSeries({
            name: "工作日",
            color: LINE_COLORS.green,
            area: false,
            data: this.data.workdayHourlyInflow || [],
          }),
        ],
      };
    },
  },
  watch: {
    storeId(val) {
      saveReportFilters({ storeId: val });
      this.load();
    },
  },
  mounted() {
    // 切换页面时直接沿用选中门店发起请求，不再等待门店列表回填默认门店
    if (this.storeId) this.load();
  },
  methods: {
    fmtNum,
    fmtPct,
    onStores(list) {
      this.stores = list || [];
      const next = pickAvailableStore(this.storeId, list);
      if (next !== this.storeId) {
        this.storeId = next;
      }
    },
    trendClass(value) {
      if (value === null || value === undefined) return "";
      if (Number(value) > 0) return "rp-trend-up";
      if (Number(value) < 0) return "rp-trend-down";
      return "rp-trend-flat";
    },
    switchYear(year) {
      if (year !== this.currentYear) {
        this.currentYear = year;
        // 年份切换同步日期锚点，保证切到日/周/月报表时沿用所选年份
        const anchor = resolveReportDate("day");
        let next = `${year}-${anchor.slice(5)}`;
        const month = parseInt(next.slice(5, 7), 10);
        const day = parseInt(next.slice(8, 10), 10);
        const leap = (year % 4 === 0 && year % 100 !== 0) || year % 400 === 0;
        if (month === 2 && day === 29 && !leap) next = `${year}-02-28`;
        rememberReportDate(next);
        saveReportFilters({ year: `${year}` });
        this.load();
      }
    },
    switchView(view) {
      if (view !== this.view) {
        this.view = view;
        this.load();
      }
    },
    load() {
      if (!this.storeId) return;
      this.loading = true;
      this.error = false;
      getReportHoliday({ storeId: this.storeId, year: this.currentYear, view: this.view })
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
