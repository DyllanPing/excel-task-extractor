<template>
  <div class="rp-report-area-compare">
    <div class="rp-head">
      <h2>区域对比报表</h2>
      <span class="rp-sub">数据来源：全区域 · 功能开发中</span>
    </div>

    <div class="rp-filters">
      <div class="rp-field">
        <span class="rp-label">门店</span>
        <report-store-select v-model="storeId" @loaded="onStores" />
      </div>
      <div class="rp-field">
        <span class="rp-label">日期</span>
        <report-date-picker v-model="date" @change="onDateChange" />
      </div>
      <div class="rp-filter-actions">
        <button class="rp-btn" @click="resetFilters">重 置</button>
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

    <template v-else>
      <section class="rp-box">
        <div class="rp-box-title">
          区域客流对比
          <span class="rp-title-note">功能开发中 · 区域级数据需要每路摄像头支持</span>
        </div>
        <div class="reg-cols">
          <div class="reg-col">
            <span class="reg-tag blue">依赖设备</span>
            <ul>
              <li v-for="item in gapList" :key="`gap-${item}`">{{ item }}</li>
            </ul>
          </div>
          <div class="reg-col">
            <span class="reg-tag blue">依赖设备</span>
            <ul>
              <li v-for="item in gapList" :key="`todo-${item}`">{{ item }}</li>
            </ul>
          </div>
        </div>
        <p class="reg-note">
          当前已支持入口摄像机的客流统计（进店 / 过店 / 高峰），区域级报表需要每路摄像机接入并配置区域区划；
          重点区域防护已上线，完整区域对比需按业务需求逐步落地。
        </p>
        <div class="reg-gap">
          <span class="reg-tag plain">功能规划中</span>
          <p>当前版本已支持入口摄像机的客流统计，区域级客流数据暂未接入。如需区域对比功能，需要每一路摄像机完成接入与区域划分配置。</p>
        </div>
      </section>

      <section class="rp-box">
        <div class="rp-box-title">
          当前已支持的同类能力
          <span class="rp-title-note">以门店入口数据作为替代参考</span>
        </div>
        <div class="reg-ai">
          <span class="reg-ai-tag">数据解读</span>
          <p>{{ capabilityText }}</p>
        </div>
        <div class="reg-stats">
          <div class="reg-stat">
            <div class="reg-stat-name">上午高峰</div>
            <div class="reg-stat-val">{{ morningPeak.hour }} 起</div>
            <div class="reg-stat-sub">{{ morningPeak.value }} 人</div>
          </div>
          <div class="reg-stat">
            <div class="reg-stat-name">晚间高峰</div>
            <div class="reg-stat-val">{{ eveningPeak.hour }} 起</div>
            <div class="reg-stat-sub">{{ eveningPeak.value }} 人</div>
          </div>
          <div class="reg-stat">
            <div class="reg-stat-name">高峰小时</div>
            <div class="reg-stat-val">{{ peakHour.hour }} 起</div>
            <div class="reg-stat-sub">峰值 {{ peakHour.value }} 人/时</div>
          </div>
        </div>
        <div v-if="analysisText" class="reg-ref">
          <span class="reg-ref-tag">AI 参考信息</span>
          <span>{{ analysisText }}</span>
        </div>
      </section>
    </template>
  </div>
</template>

<script>
import { getReportAreaCompare } from "@/api/user/report";
import { fmtNum } from "../utils";
import {
  getReportFilters,
  saveReportFilters,
  resolveReportDate,
  rememberReportDate,
  pickAvailableStore,
} from "../filter-cache";
import ReportStoreSelect from "../components/store-select.vue";
import ReportDatePicker from "../components/report-date-picker.vue";

export default {
  name: "ReportAreaCompare",
  components: {
    ReportStoreSelect,
    ReportDatePicker,
  },
  data() {
    const filters = getReportFilters();
    return {
      storeId: filters.storeId || "",
      stores: [],
      date: resolveReportDate("day"),
      loading: false,
      error: false,
      data: {},
    };
  },
  computed: {
    gapList() {
      return [
        "主展区 CAM-03：区域内客流统计",
        "试用区 CAM-04：区域内客流统计",
        "收银区 CAM-02：排队超时分析",
        "休息区 CAM-05：区域内客流统计",
      ];
    },
    hourlySeries() {
      const series = (this.data && this.data.entryHourlyInflow) || [];
      return Array.isArray(series) ? series.map((value) => Number(value) || 0) : [];
    },
    morningPeak() {
      return this.findPeak(0, 12);
    },
    eveningPeak() {
      return this.findPeak(13, 23);
    },
    peakHour() {
      return this.findPeak(0, 23);
    },
    capabilityText() {
      const list = (this.data && this.data.analysis) || [];
      const first = list.find((item) => item && item.text);
      if (first) return first.text;
      const name = (this.data && this.data.storeName) || "当前门店";
      return `${name}已接入入口摄像机客流统计，区域级数据暂未接入，以下以门店整体入口数据作为替代参考。`;
    },
    analysisText() {
      if (!this.data || !this.data.hasData) return "";
      const date = this.data.date || "";
      const current = this.stores.find((item) => item.id === this.storeId);
      const name = (current && current.name) || "当前门店";
      return `${name} ${date} 上午高峰 ${this.morningPeak.hour}（${this.morningPeak.value} 人），`
        + `晚间高峰 ${this.eveningPeak.hour}（${this.eveningPeak.value} 人），`
        + `高峰小时客流 ${this.peakHour.value} 人/时。`;
    },
  },
  watch: {
    storeId(val) {
      saveReportFilters({ storeId: val });
      this.load();
    },
    date(val) {
      if (val) rememberReportDate(val);
    },
  },
  mounted() {
    // 切换页面时直接沿用选中门店发起请求，不再等待门店列表回填默认门店
    if (this.storeId) this.load();
  },
  methods: {
    fmtNum,
    findPeak(from, to) {
      const series = this.hourlySeries;
      let hour = from;
      let value = 0;
      for (let i = from; i <= to && i < series.length; i += 1) {
        if (series[i] > value) {
          value = series[i];
          hour = i;
        }
      }
      return { hour: `${String(hour).padStart(2, "0")}:00`, value: fmtNum(value) };
    },
    onStores(list) {
      this.stores = list || [];
      const next = pickAvailableStore(this.storeId, list);
      if (next !== this.storeId) {
        this.storeId = next;
      }
    },
    onDateChange() {
      rememberReportDate(this.date);
      this.load();
    },
    resetFilters() {
      this.date = resolveReportDate("day");
      this.storeId = pickAvailableStore("", this.stores) || this.storeId;
      this.load();
    },
    load() {
      if (!this.storeId) return;
      this.loading = true;
      this.error = false;
      getReportAreaCompare({ storeId: this.storeId, date: this.date })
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
.reg-cols {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
  margin-top: 14px;
}
.reg-col {
  background: #f7f8fa;
  border-radius: 8px;
  padding: 12px 16px 8px;
  ul {
    margin: 8px 0 0;
    padding: 0;
    list-style: none;
  }
  li {
    position: relative;
    padding: 7px 0 7px 14px;
    border-bottom: 1px dashed #e9ebf0;
    font-size: 12px;
    color: #595959;
    &:last-child {
      border-bottom: none;
    }
    &::before {
      content: "•";
      position: absolute;
      left: 2px;
      color: #b0b5bf;
    }
  }
}
.reg-tag {
  display: inline-block;
  padding: 2px 8px;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 500;
  &.blue {
    background: #eef4ff;
    color: #2d68f6;
  }
  &.orange {
    background: #fff4e6;
    color: #b45309;
  }
  &.plain {
    background: #f2f3f5;
    color: #595959;
  }
}
.reg-note {
  margin: 12px 0 0;
  font-size: 12px;
  line-height: 1.8;
  color: #8a9099;
}
.reg-gap {
  margin-top: 14px;
  padding: 12px 16px;
  background: #ffffff;
  border: 1px solid #e6e8ec;
  border-radius: 8px;
  p {
    margin: 8px 0 0;
    font-size: 12px;
    line-height: 1.8;
    color: #8a9099;
  }
}
.reg-ai {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  margin-top: 12px;
  padding: 12px 16px;
  background: #f5f6f7;
  border-radius: 8px;
  p {
    margin: 0;
    font-size: 13px;
    line-height: 1.8;
    color: #3a3f47;
  }
}
.reg-ai-tag {
  flex: 0 0 auto;
  margin-top: 2px;
  padding: 0 6px;
  border-radius: 4px;
  background: #2d68f6;
  color: #fff;
  font-size: 11px;
  line-height: 18px;
}
.reg-stats {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px;
  margin-top: 14px;
}
.reg-stat {
  padding: 14px 16px;
  background: #f7f8fa;
  border-radius: 8px;
}
.reg-stat-name {
  font-size: 12px;
  color: #8a9099;
}
.reg-stat-val {
  margin-top: 8px;
  font-size: 22px;
  font-weight: 600;
  color: #1f2329;
}
.reg-stat-sub {
  margin-top: 6px;
  font-size: 12px;
  color: #8a9099;
}
.reg-ref {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 14px;
  padding: 10px 14px;
  background: #f3f7ff;
  border-radius: 8px;
  font-size: 12px;
  color: #3d5fc4;
}
.reg-ref-tag {
  flex: 0 0 auto;
  padding: 0 6px;
  border-radius: 4px;
  background: #e4edff;
  color: #2d68f6;
  line-height: 18px;
}
</style>
