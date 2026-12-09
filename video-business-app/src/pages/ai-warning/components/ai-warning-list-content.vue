<template>
  <view class="ai-warning-list">
    <view class="list-body">
      <view class="list-header">
      <view class="search-input-wrap">
        <image src="/static/images/mine/group/icon_search.png" class="search-icon" />
        <input
          v-model="form.equipmentName"
          class="search-input"
          type="text"
          maxlength="50"
          placeholder="请输入设备名称"
          confirm-type="search"
          @confirm="onSearch"
        />
        <u-icon
          v-if="form.equipmentName"
          name="close-circle-fill"
          size="16"
          color="#cccccc"
          @click="onClearEquipmentName"
        ></u-icon>
      </view>
      <view class="filter-btn" @click="onFilter">
        <image src="/static/images/ai-warning/select-blue.png" class="filter-icon" />
        <text class="filter-text">筛选</text>
      </view>
    </view>

    <scroll-view
      v-if="warningList.length > 0 || listLoading"
      scroll-y
      class="warning-list"
      :lower-threshold="80"
      @scrolltolower="onScrollToLower"
      refresher-enabled   
      :refresher-triggered="refresherTriggered" 
      @refresherrefresh="onRefresh" 
    >
      <ai-warning-list-item
        v-for="(item, index) in warningList"
        :key="index"
        :item="item"
        @click="onCardClick"
        @false-alarm="onFalseAlarm"
      />
      <view v-if="listLoading" class="loading-state">
        <text class="loading-text">加载中...</text>
      </view>
    </scroll-view>
    <view class="empty-state" v-if="!listLoading && warningList.length === 0">
      <image src="/static/images/device/warning/icon_empty.png" class="empty-icon" />
      <text class="empty-text">暂无预警信息</text>
    </view>
    </view>

    <view class="overlay-slot">
    <u-popup
      :show="showFilterPopup"
      mode="right"
      :closeOnClickOverlay="true"
      @close="closeFilterPopup"
    >
      <view class="filter-popup" @click.stop>
        <view class="filter-header">
          <u-icon name="close" size="18" color="#666666" @click="closeFilterPopup"></u-icon>
          <text class="filter-title">筛选</text>
          <text class="reset-text" @click="onResetFilter">重置</text>
        </view>

        <scroll-view scroll-y class="filter-body">
          <view class="filter-section">
            <text class="section-title">预警类型</text>
            <view class="tag-group">
              <view
                v-for="item in algorithmOptions"
                :key="item.value"
                :class="['filter-tag', { active: filterForm.algorithmId === item.value }]"
                @click="onSelectFilter('algorithmId', item.value)"
              >
                {{ item.label }}
              </view>
            </view>
          </view>

          <view class="filter-section">
            <text class="section-title">预警日期</text>
            <view class="date-row">
              <view class="date-input" @click="onSelectDate('startDate')">
                <text :class="['date-text', { placeholder: !filterForm.startDate }]">
                  {{ filterForm.startDate || "开始日期" }}
                </text>
                <u-icon name="calendar" size="16" color="#9aa0aa"></u-icon>
              </view>
              <text class="date-split">至</text>
              <view class="date-input" @click="onSelectDate('endDate')">
                <text :class="['date-text', { placeholder: !filterForm.endDate }]">
                  {{ filterForm.endDate || "结束日期" }}
                </text>
                <u-icon name="calendar" size="16" color="#9aa0aa"></u-icon>
              </view>
            </view>
          </view>
        </scroll-view>

        <view class="filter-footer">
          <view class="footer-btn cancel-btn" @click="closeFilterPopup">取消</view>
          <view class="footer-btn confirm-btn" @click="onConfirmFilter">确定</view>
        </view>
      </view>
      <comp-calendar
      ref="startCalendar"
      :date="filterForm.startDate"
      :startDate="pickerMinDate"
      :endDate="pickerMaxDate"
      @confirm="onConfirmStartDate"
    />
    <comp-calendar
      ref="endCalendar"
      :date="filterForm.endDate"
      :startDate="pickerMinDate"
      :endDate="pickerMaxDate"
      @confirm="onConfirmEndDate"
    />
    </u-popup>


    </view>
  </view>
</template>

<script>
import AiWarningListItem from "./ai-warning-list-item.vue";
import CompCalendar from "@/pages/device/monitor/components/comp-calendar/index.vue";
import { getWarnList, getWarnTypeList } from "@/api/ai-warning";
import { formatTime } from "@/utils/common";
import { toast } from "@/plugins/message";

export default {
  name: "AiWarningListContent",
  components: {
    AiWarningListItem,
    CompCalendar,
  },
  data() {
    return {
      form: {
        equipmentName: "",
      },
      filterForm: {
        algorithmId: "",
        startDate: "",
        endDate: "",
      },
      searchForm: {},
      page: {
        pageNum: 1,
        pageSize: 15,
      },
      algorithmOptions: [{ label: "全部", value: "" }],
      warningList: [],
      total: 0,
      listLoading: false,
      showFilterPopup: false,
      currentDateField: "",
      refresherTriggered: false,
    };
  },
  computed: {
    pickerMinDate() {
      const minDate = new Date();
      minDate.setMonth(minDate.getMonth() - 6);
      return formatTime(minDate, "yyyy-MM-dd");
    },
    pickerMaxDate() {
      return formatTime(new Date(), "yyyy-MM-dd");
    },
  },
  created() {
    this.getWarnTypeList();
    this.getList(true);
  },
  methods: {
    onRefresh(){
      this.refresherTriggered = true;
      this.getList(true);
      setTimeout(() => {
        this.refresherTriggered = false;
      }, 1000);
    },
    getWarnTypeList() {
      getWarnTypeList().then((res) => {
        const options = (res.data || []).map((item) => ({
          label: item.algorithmName,
          value: item.id,
        }));
        this.algorithmOptions = [{ label: "全部", value: "" }, ...options];
      });
    },
    buildListParams() {
      const params = {
        ...this.page,
        ...this.searchForm,
      };

      if (!params.algorithmId) {
        params.algorithmId = 0;
      }
      if (!params.equipmentName) {
        delete params.equipmentName;
      }

      const { startDate, endDate } = params;
      if (startDate && endDate) {
        params.startTime = `${startDate} 00:00:00`;
        params.endTime = `${endDate} 23:59:59`;
      }
      delete params.startDate;
      delete params.endDate;

      return params;
    },
    mapRecordToItem(item) {
      return {
        ...item,
        deviceName: item.equipmentName || item.deviceName || "",
        alarmType: item.algorithmName || item.alarmType || "",
        alarmTime: item.alarmTime || "",
        thumbnail: item.imageUrl || item.thumbnail || "",
        deviceCode: item.deviceCode || "",
        channelNumber: item.channelNumber || "",
        pushMethod: item.pushMethod || "",
        syncStatus: item.syncStatus || "",
        pushStatus: item.pushStatus || "",
      };
    },
    getList(reset = false) {
      if (this.listLoading) {
        return;
      }
      if (reset) {
        this.page.pageNum = 1;
        this.warningList = [];
      }

      this.listLoading = true;
      getWarnList(this.buildListParams())
        .then((res) => {
          const records = (res.data?.records || []).map((item) => this.mapRecordToItem(item));
          this.warningList = reset ? records : [...this.warningList, ...records];
          this.total = res.data?.total || 0;
        })
        .finally(() => {
          this.listLoading = false;
        });
    },
    onSearch() {
      this.page.pageNum = 1;
      this.searchForm = {
        equipmentName: this.form.equipmentName,
        algorithmId: this.filterForm.algorithmId,
        startDate: this.filterForm.startDate,
        endDate: this.filterForm.endDate,
      };
      this.getList(true);
    },
    onClearEquipmentName() {
      this.form.equipmentName = "";
      this.onSearch();
    },
    onFilter() {
      this.showFilterPopup = true;
    },
    closeFilterPopup() {
      this.showFilterPopup = false;
    },
    onSelectFilter(field, value) {
      this.filterForm[field] = value;
    },
    onSelectDate(field) {
      this.currentDateField = field;
      if (field === "startDate") {
        this.$refs.startCalendar.open();
        return;
      }
      this.$refs.endCalendar.open();
    },
    onConfirmStartDate(date) {
      this.filterForm.startDate = date;
      if (this.filterForm.endDate && this.filterForm.endDate < date) {
        this.filterForm.endDate = "";
      }
    },
    onConfirmEndDate(date) {
      if (this.filterForm.startDate && date < this.filterForm.startDate) {
        toast("结束日期不能早于开始日期");
        return;
      }
      this.filterForm.endDate = date;
    },
    validateDateRange() {
      const { startDate, endDate } = this.filterForm;
      if ((startDate && !endDate) || (!startDate && endDate)) {
        toast("请同时选择开始日期和结束日期");
        return false;
      }
      return true;
    },
    onResetFilter() {
      this.filterForm = {
        algorithmId: "",
        startDate: "",
        endDate: "",
      };
    },
    onConfirmFilter() {
      if (!this.validateDateRange()) {
        return;
      }
      this.showFilterPopup = false;
      this.onSearch();
    },
    onScrollToLower() {
      if (this.listLoading || this.warningList.length >= this.total) {
        return;
      }
      this.page.pageNum += 1;
      this.getList(false);
    },
    onCardClick(item) {
      if (!item.imageUrl && !item.thumbnail) {
        return;
      }
      uni.previewImage({
        current: 0,
        urls: [item.imageUrl || item.thumbnail],
      });
    },
    onFalseAlarm() {
      this.getList(true);
    },
  },
};
</script>

<style scoped lang="scss">
.ai-warning-list {
  height: 100%;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.list-body {
  height: 100%;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.overlay-slot {
  flex: none;
  height: 0;
  overflow: visible;

  :deep(.u-popup) {
    flex: none !important;
  }
}

.list-header {
  flex-shrink: 0;
  height: 120rpx;
  padding: 24rpx 32rpx;
  box-sizing: border-box;
  display: flex;
  align-items: center;
  gap: 20rpx;
}

.search-input-wrap {
  flex: 1;
  height: 72rpx;
  border-radius: 36rpx;
  padding: 0 24rpx;
  display: flex;
  align-items: center;
  gap: 12rpx;
  background-color: #ffffff;
}

.search-icon {
  width: 32rpx;
  height: 32rpx;
  flex-shrink: 0;
}

.search-input {
  flex: 1;
  height: 72rpx;
  font-size: 28rpx;
  color: #222222;
}

.filter-btn {
  height: 72rpx;
  padding: 0 28rpx;
  background-color: #edf2ff;
  border-radius: 36rpx;
  display: flex;
  align-items: center;
  gap: 8rpx;
  flex-shrink: 0;
}

.filter-icon {
  width: 28rpx;
  height: 28rpx;
}

.filter-text {
  font-size: 26rpx;
  color: #4c72f7;
}

.warning-list {
  height: calc(
    100vh - var(--status-bar-height) - 96rpx - 88rpx - 120rpx -
      var(--window-bottom)
  ) !important;
  padding: 24rpx 32rpx;
  box-sizing: border-box;
}

.empty-state {
  height: calc(
    100vh - var(--status-bar-height) - 96rpx - 88rpx - 120rpx -
      var(--window-bottom)
  );
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 100rpx 0;
  box-sizing: border-box;
}

.empty-icon {
  width: 200rpx;
  height: 200rpx;
  margin-bottom: 24rpx;
}

.empty-text {
  font-size: 28rpx;
  color: #999999;
}

.loading-state {
  display: flex;
  justify-content: center;
  padding: 24rpx 0 40rpx;
}

.loading-text {
  font-size: 24rpx;
  color: #999999;
}

.filter-popup {
  width: 620rpx;
  height: 100vh;
  background-color: #ffffff;
  display: flex;
  flex-direction: column;
}

.filter-header {
  position: relative;
  box-sizing: border-box;
  height: calc(96rpx + var(--status-bar-height));
  padding: var(--status-bar-height) 24rpx 0;
  border-bottom: 1rpx solid #f2f4f7;
  display: flex;
  align-items: center;
}

.filter-title {
  position: absolute;
  left: 50%;
  transform: translateX(-50%);
  font-size: 34rpx;
  font-weight: 600;
  color: #222222;
}

.reset-text {
  margin-left: auto;
  font-size: 26rpx;
  color: #5a83ff;
}

.filter-body {
  flex: 1;
  min-height: 0;
  height: 0;
  padding: 24rpx;
  box-sizing: border-box;
}

.filter-section {
  margin-bottom: 32rpx;
}

.section-title {
  display: block;
  margin-bottom: 16rpx;
  font-size: 30rpx;
  font-weight: 600;
  color: #222222;
}

.tag-group {
  display: flex;
  flex-wrap: wrap;
  gap: 16rpx;
}

.filter-tag {
  min-width: 120rpx;
  height: 56rpx;
  padding: 0 20rpx;
  border-radius: 8rpx;
  background: #f4f6fa;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24rpx;
  color: #666666;
}

.filter-tag.active {
  background: #edf2ff;
  color: #4c72f7;
}

.date-row {
  display: flex;
  align-items: center;
  gap: 12rpx;
}

.date-input {
  flex: 1;
  height: 72rpx;
  padding: 0 16rpx;
  border-radius: 8rpx;
  background: #f4f6fa;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.date-text {
  font-size: 24rpx;
  color: #222222;
}

.date-text.placeholder {
  color: #9aa0aa;
}

.date-split {
  font-size: 24rpx;
  color: #a0a6b0;
}

.filter-footer {
  padding: 20rpx 24rpx calc(20rpx + constant(safe-area-inset-bottom));
  padding: 20rpx 24rpx calc(20rpx + env(safe-area-inset-bottom));
  border-top: 1rpx solid #f2f4f7;
  display: flex;
  gap: 16rpx;
}

.footer-btn {
  flex: 1;
  height: 76rpx;
  border-radius: 38rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 30rpx;
  font-weight: 500;
}

.cancel-btn {
  background: #f3f5f9;
  color: #9aa0aa;
}

.confirm-btn {
  background: #4c72f7;
  color: #ffffff;
}
</style>
