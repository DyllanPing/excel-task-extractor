<!--
 - 视频监控-上美团（入口按钮 + 绑定/解绑弹窗，复用 comp-push-meituan）
-->
<template>
  <div class="monitor-meituan-wrap">
    <div
      v-if="showMeituan"
      class="up-meituan-icon"
      :class="{ 'is-bound': isMeituanBinded }"
      @click="onMeituanClick"
    >
      {{ entryButtonLabel }}
    </div>
    <comp-push-meituan
      ref="compPushMeituan"
      @meituanBind="meituanBind"
      @meituanUnbind="meituanUnbind"
    />
  </div>
</template>

<script>
import CompPushMeituan from "@/views/admin/device/components/comp-push-meituan/index.vue";

export default {
  name: "MonitorMeituan",
  components: { CompPushMeituan },
  props: {
    deviceId: {
      type: String,
      default: "",
    },
    /** 管理端代操作时的目标用户 ID */
    userId: {
      type: [String, Number],
      default: "",
    },
    /** 是否展示上美团入口（接口 meiTuan） */
    showMeituan: {
      type: Boolean,
      default: false,
    },
    /** 是否已绑定美团 */
    isMeituanBinded: {
      type: Boolean,
      default:  false,
    },
  },
  data() {
    return {};
  },
  computed: {
    entryButtonLabel() {
      return this.isMeituanBinded ? "已绑定" : "上美团";
    },
  },
  methods: {
    onMeituanClick() {
      this.$refs.compPushMeituan.open({
        id: this.deviceId,
        userId: this.userId,
      });
    },
    meituanBind() {
      this.$emit('update:isMeituanBinded', true);
    },
    meituanUnbind() {
      this.$emit('update:isMeituanBinded', false);
    },
  },
};
</script>

<style scoped lang="scss">
.monitor-meituan-wrap {
  display: inline-flex;
  align-items: center;
}
.up-meituan-icon {
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 8px 16px;
  background: #ffffff;
  border: 1px solid #d9d9d9;
  border-radius: 2px;
  cursor: pointer;
  &::before {
    content: "";
    display: inline-block;
    width: 20px;
    height: 20px;
    margin-right: 4px;
    background-image: url("~@/assets/images/monitor/up-meituan.png");
    background-size: contain;
  }
  &.is-bound {
    color: #52c41a;
    border-color: #b7eb8f;
    background: #f6ffed;
  }
}
</style>
