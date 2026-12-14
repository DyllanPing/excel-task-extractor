<template>
  <el-dialog
    :visible.sync="visible"
    width="500px"
    custom-class="announcement-dialog"
    append-to-body
    :show-close="false"
    :close-on-click-modal="false"
    :before-close="onBeforeClose"
  >
    <template #title>
      <div class="announcement-dialog__title">
        <span class="announcement-dialog__tag">发版公告</span>
        <span class="announcement-dialog__name">{{ dialogTitle }}</span>
      </div>
    </template>

    <div
      v-if="releaseTime"
      class="announcement-dialog__time"
    >
      发布时间：{{ releaseTime }}
    </div>
    <div class="announcement-dialog__content">{{ content }}</div>

    <template #footer>
      <el-button
        type="primary"
        class="announcement-dialog__confirm"
        :loading="confirming"
        @click="onKnow"
      >
        我知道了
      </el-button>
    </template>
  </el-dialog>
</template>

<script>
import { confirmAnnouncement, getCurrentAnnouncement } from "@/api/announcement";

export default {
  name: "VbwAnnouncementDialog",

  data() {
    return {
      visible: false,
      confirming: false,
      announcement: null,
    };
  },

  computed: {
    dialogTitle() {
      const version = (this.announcement && this.announcement.version) || "";
      const appTitle = process.env.VUE_APP_TITLE || "";
      return version ? `${appTitle} V${version} 新版本发布` : `${appTitle} 新版本发布`;
    },
    releaseTime() {
      return (this.announcement && this.announcement.releaseDate) || "";
    },
    content() {
      return (this.announcement && this.announcement.content) || "";
    },
  },

  created() {
    this.fetchCurrent();
  },

  methods: {
    /**
     * 拉取当前公告。无公告或本人已确认则不弹窗。
     * 是否弹窗只看 confirmed，与轮播开关无关。
     */
    async fetchCurrent() {
      try {
        const res = await getCurrentAnnouncement();
        const data = res && res.data;
        if (!data || data.confirmed !== false) {
          return;
        }
        this.announcement = data;
        this.visible = true;
      } catch (error) {
        this.visible = false;
      }
    },
    /**
     * 关闭（稍后查看）：不调用确认，下次进入仍会提示
     */
    onBeforeClose(done) {
      if (this.confirming) {
        return;
      }
      done();
    },
    /**
     * 我知道了：按版本确认，成功后关闭
     */
    async onKnow() {
      const version = this.announcement && this.announcement.version;
      if (!version || this.confirming) {
        return;
      }
      this.confirming = true;
      try {
        await confirmAnnouncement({ version });
        this.visible = false;
      } catch (error) {
        // 失败提示由请求拦截器处理，弹窗保持打开
      } finally {
        this.confirming = false;
      }
    },
  },
};
</script>

<style lang="scss">
.announcement-dialog {
  border-radius: 8px;
  overflow: hidden;

  .el-dialog__header {
    display: flex;
    align-items: center;
    height: 56px;
    margin: 0;
    padding: 0 48px 0 20px;
    background: #2d68f6;
    box-sizing: border-box;
  }

  // .el-dialog__headerbtn {
  //   top: 50%;
  //   right: 16px;
  //   transform: translateY(-50%);

  //   .el-dialog__close {
  //     color: #ffffff;
  //     font-size: 18px;
  //     font-weight: 600;
  //   }

  //   &:hover .el-dialog__close {
  //     color: #ffffff;
  //     opacity: 0.85;
  //   }
  // }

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

  &__confirm {
    min-width: 88px;
    height: 32px;
    padding: 0 16px;
    border-radius: 4px;
  }
}
</style>
