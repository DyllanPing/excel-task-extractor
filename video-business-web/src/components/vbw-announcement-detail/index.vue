<template>
  <el-dialog
    :visible="visible"
    width="500px"
    custom-class="announcement-detail"
    append-to-body
    :show-close="false"
    :close-on-click-modal="false"
    @close="onClose"
  >
    <template #title>
      <div class="announcement-detail__title">
        <span class="announcement-detail__tag">{{ tag || "发版公告" }}</span>
        <span class="announcement-detail__name">{{ title }}</span>
      </div>
    </template>

    <div
      v-if="releaseTime"
      class="announcement-detail__time"
    >
      发布时间：{{ releaseTime }}
    </div>
    <div
      v-loading="loading"
      class="announcement-detail__content"
    >
      {{ content }}
    </div>

    <template #footer>
      <el-button
        type="primary"
        class="announcement-detail__close"
        @click="onClose"
      >
        关闭
      </el-button>
    </template>
  </el-dialog>
</template>

<script>
export default {
  name: "VbwAnnouncementDetail",

  props: {
    visible: {
      type: Boolean,
      default: false,
    },
    // 发版公告、系统公告、活动公告等
    tag: {
      type: String,
      default: "发版公告",
    },
    title: {
      type: String,
      default: "",
    },
    releaseTime: {
      type: String,
      default: "",
    },
    content: {
      type: String,
      default: "",
    },
    loading: {
      type: Boolean,
      default: false,
    },
  },

  methods: {
    onClose() {
      this.$emit("update:visible", false);
      this.$emit("close");
    },
  },
};
</script>

<style lang="scss">
.announcement-detail {
  border-radius: 8px;
  overflow: hidden;

  .el-dialog__header {
    display: flex;
    align-items: center;
    height: 56px;
    margin: 0;
    padding: 0 20px;
    background: #2d68f6;
    box-sizing: border-box;
  }

  .el-dialog__body {
    padding: 20px 24px 8px;
  }

  .el-dialog__footer {
    padding: 12px 24px 16px;
    border-top: 1px solid #f0f0f0;
  }

  &__title {
    display: flex;
    align-items: center;
    min-width: 0;
  }

  &__tag {
    flex-shrink: 0;
    height: 22px;
    margin-right: 10px;
    padding: 0 8px;
    border-radius: 4px;
    background: #ffffff;
    color: #2d68f6;
    font-size: 12px;
    font-weight: 500;
    line-height: 22px;
  }

  &__name {
    overflow: hidden;
    color: #ffffff;
    font-family: PingFangSC-Medium, sans-serif;
    font-size: 16px;
    font-weight: 500;
    line-height: 24px;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  &__time {
    margin-bottom: 16px;
    color: rgba(0, 0, 0, 0.45);
    font-size: 14px;
    line-height: 22px;
  }

  &__content {
    height: 260px;
    overflow-y: auto;
    color: rgba(0, 0, 0, 0.85);
    font-size: 14px;
    line-height: 26px;
    white-space: pre-wrap;
    word-break: break-word;
  }

  &__close {
    min-width: 88px;
    height: 32px;
    padding: 0 16px;
    border-radius: 4px;
  }
}
</style>
