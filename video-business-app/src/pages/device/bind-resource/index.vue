<template>
  <view
    class="bind-resource"
  >
    <vba-navbar text="绑定资源包" background="rgba(0,0,0,0)" />

    <scroll-view
      class="bind-resource__scroll"
      scroll-y
    >
      <view
        v-for="pkg in packageList"
        :key="pkg.id"
        class="bind-resource__pkg-wrap"
        :class="{ 'bind-resource__pkg-wrap--expired': pkg.expired }"
      >
        <resource-package-card
          :title="pkg.title"
          balance-label="剩余量"
          :balance-value="pkg.remainingText"
          :id="String(pkg.id)"
          :validate="pkg.startDate + ' 至 ' + pkg.endDate"
          :serial-number="pkg.serialNumber"
          :order-source="pkg.orderSource"
          :selected="String(selectedId) === String(pkg.id)"
          @click="onSelectPackage(pkg)"
        />
      </view>
      <view v-if="!loading && packageList.length === 0" class="bind-resource__empty">
        <text>暂无资源包</text>
      </view>
    </scroll-view>

    <view class="bind-resource__footer safe-area-bottom">
      <view class="bind-resource__btn bind-resource__btn--cancel" @click="onCancel">
        取消
      </view>
      <view
        class="bind-resource__btn bind-resource__btn--confirm"
        :class="{ 'bind-resource__btn--disabled': !canSubmit }"
        @click="onConfirm"
      >
        确定
      </view>
    </view>

    <u-loading-page
      :loading="loading"
      loading-mode="semicircle"
      loading-text="加载中.."
    />
  </view>
</template>

<script>
import {
  getResPackageList,
} from '@/api/device/setting';
import {  bindDevices} from '@/api/device';
import ResourcePackageCard from '@/pages/device/monitor/components/resource-package-card';
import { toast } from '@/plugins/message';

export default {
  name: 'BindResource',
  components: {
    ResourcePackageCard,
  },
  data() {
    return {
      equipmentId: '',
      loading: false,
      submitting: false,
      packageList: [],
      selectedId: '',
      boundResourceId: '',
    };
  },
  computed: {
    canSubmit() {
      return !!this.selectedId && !this.submitting ;
    },
  }, 
  onLoad(options) {
    console.log("equipmentId");
    
    this.equipmentId = options.equipmentId;
    if (!this.equipmentId) {
      toast('缺少设备参数');
      setTimeout(() => this.$tab.navigateBack(), 1500);
      return;
    }
    this.loadData();
  },
  methods: {
    /** 根据云存天数、场景等字段生成卡片标题文案 */
    computeResourceTitle(item) {
      if (Number(item.cloudRecordDays) === 0 && !item.scene) return '云存包';
      return (
        '云存储' +
        item.cloudRecordDays +
        '天' +
        (item.scene ? ' | ' + item.scene : '')
      );
    },
    /** 按到期日判断是否已过期（当天 0 点起算） */
    isExpired(item) {
      if (!item.endDate) return false;
      const endDate = new Date(String(item.endDate).replace(/-/g, '/'));
      const now = new Date();
      now.setHours(0, 0, 0, 0);
      return endDate < now;
    },
    /** 接口单条记录转列表展示结构（标题、剩余量、过期标记等） */
    normalizeItem(raw) {
      const expired = this.isExpired(raw);
      return {
        ...raw,
        title: this.computeResourceTitle(raw),
        remainingText: raw.usingStatus || '0/0',
        startDate: raw.startDate || '--',
        endDate: raw.endDate || '--',
        expired,
      };
    },
    /** 加载当前账号下的资源包列表 */
    async loadData() {
      this.loading = true;
      try {
        const listRes = await getResPackageList();

        console.log("listRes", listRes);
        
        const rows = listRes.data || [];
        if (rows.length === 0) {
          toast('暂无资源包');
        }
        this.packageList = rows.map((item) => this.normalizeItem(item));
      } catch (e) {
        console.error(e);
        toast('加载失败，请稍后重试');
      } finally {
        this.loading = false;
      }
    },
    /** 点击卡片记录选中 id */
    onSelectPackage(pkg) {
      this.selectedId = pkg.id;
    },
    /** 放弃选择，返回上一页 */
    onCancel() {
      this.$tab.navigateBack();
    },
    /** 提交所选资源包绑定设备；未变更则提示并返回 */
    onConfirm() {
      if (!this.canSubmit ) return;
      if (this.selectedId === this.boundResourceId) {
        toast('未变更资源包');
        this.$tab.navigateBack();
        return;
      }
      console.log( ' this.selectedId  ' , this.selectedId );
      
      this.submitting = true;
      const data = {
        resourceId: this.selectedId,
        equipmentIds:[
          this.equipmentId
        ]
      };
      bindDevices(data)
        .then((res) => {
          toast(res.data || '保存成功');
          setTimeout(() => {
            this.$tab.navigateBack();
          }, 1500);
        })
        .catch(() => {})
        .finally(() => {
          setTimeout(() => {
            this.submitting = false;
          }, 1500);
        });
    },
  },
};
</script>

<style scoped lang="scss">
.bind-resource {
  min-height: 100vh;
  width: 100%;
  background: linear-gradient(180deg, #e8f1ff 0%, #eef2f5 40%, #f5f7f9 100%);
  display: flex;
  flex-direction: column;
  box-sizing: border-box;
  padding-top: calc(var(--status-bar-height));

  &__scroll {
    flex: 1;
    height: 0;
    padding: 0 32rpx;
    padding-bottom: calc(140rpx + env(safe-area-inset-bottom));
    box-sizing: border-box;
  }

  &__pkg-wrap {
    &--expired {
      opacity: 0.45;
    }
  }

  &__empty {
    padding: 80rpx 0;
    text-align: center;
    font-size: 28rpx;
    color: #a6b0ba;
  }

  &__footer {
    position: fixed;
    left: 0;
    right: 0;
    bottom: 0;
    display: flex;
    gap: 24rpx;
    padding: 24rpx 32rpx;
    padding-bottom: calc(24rpx + env(safe-area-inset-bottom));
    background: rgba(245, 247, 249, 0.96);
    box-shadow: 0 -4rpx 24rpx rgba(0, 0, 0, 0.06);
    z-index: 10;
  }

  &__btn {
    flex: 1;
    height: 88rpx;
    line-height: 88rpx;
    text-align: center;
    border-radius: 44rpx;
    font-size: 32rpx;
    font-weight: 500;
  }

  &__btn--cancel {
    background: #e8eaed;
    color: #222222;
  }

  &__btn--confirm {
    background: #436FFF;
    color: #ffffff;
  }

  &__btn--disabled {
    opacity: 0.45;
    pointer-events: none;
  }
}

.safe-area-bottom {
  padding-bottom: calc(24rpx + constant(safe-area-inset-bottom));
  padding-bottom: calc(24rpx + env(safe-area-inset-bottom));
}
</style>
