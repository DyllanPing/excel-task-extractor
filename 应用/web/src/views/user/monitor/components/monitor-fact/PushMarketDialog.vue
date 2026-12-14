<template>
  <div class="push-market-root">
    <div
      v-if="showPushMarket"
      class="up-shijianju-icon"
      :class="{ 'is-bound': ifPushed == 1 }"
      @click="onPushMarketBtnClick"
    >
    {{ entryButtonLabel }}
    </div>
    <push-market ref="PushMarket" @marketBind="marketBind" @marketUnbind="marketUnbind" />
  </div>
</template>

<script>
import PushMarket from '@/views/admin/device/components/comp-push-market/index.vue';

export default {
  name: 'PushMarketDialog',
  components: { PushMarket },
  props: {
    /** 是否展示推送市监局入口（接口 pushMclz） */
    showPushMarket: {
      type: Boolean,
      default: false
    },
    /** 推送状态：1 表示已推送，入口禁用 */
    ifPushed: {
      type: Number,
      default: 0
    },
    devicePushMarket: {
      type: Object,
      default: () => ({
        id: '',
        name: '',
      }) 
    }
  },
  computed: {
    entryButtonLabel() {
      return this.ifPushed == 1 ? "推送详情" : "推送市监局";
    },
  },
  methods: {
    onPushMarketBtnClick(mode) {
      const marketMode = mode || (this.ifPushed == 1 ? "update" : "push");
      this.$refs.PushMarket.open(this.devicePushMarket, marketMode);
    },
    marketBind() {
      this.$emit('update:ifPushed', 1);
    },
    marketUnbind() {
      this.$emit('update:ifPushed', 0);
    },
  }
};
</script>

<style lang="scss" scoped>
.push-market-root {
  display: inline-flex;
  align-items: center;
}

.up-shijianju-icon {
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 8px 16px;
  background: #ffffff;
  border: 1px solid #d9d9d9;
  border-radius: 2px;
  cursor: pointer;
  &::before {
    content: '';
    display: inline-block;
    width: 20px;
    height: 20px;
    margin-right: 4px;
    background-image: url('~@/assets/images/monitor/shi_jian_ju.svg');
    background-size: contain;
  }
  &.is-disabled {
    pointer-events: none;
    opacity: 0.5;
    cursor: not-allowed;
  }
  &.is-bound {
    color: #52c41a;
    border-color: #b7eb8f;
    background: #f6ffed;
  }
}
</style>
