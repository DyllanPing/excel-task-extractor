<template>
  <vbw-dialog
    title=""
    :visible="visible"
    width="1000px"
    cancel-text=""
    confirm-text=""
    @cancel="onCancel"
  >
    <div class="user-guide-wrapper">
      <div class="user-guide-title">
        <img
          class="user-guide-title-icon"
          src="@/assets/images/layout/question.png"
          alt="问题"
        />

        <span class="user-guide-title-text">帮助</span>
      </div>
      <div class="user-guide-content">
        如果您对平台操作有疑问，
        <br />
        请下载《用户操作手册》，查看并了解平台使用方法。
      </div>
      <div class="user-guide-footer">
        <img
          class="user-guide-footer-picture"
          src="@/assets/images/layout/picture.png"
          alt="图片"
        />
        <div class="user-guide-footer-download">
          <div class="detail">
            《用户操作手册》提供了平台使用方法，也许能解决你在使用过程中产生的疑问，帮助您快速熟悉我们。
          </div>
          <!--  下载静态文件 assets/doc.txt  -->
          <div
            class="download"
            @click="onDownload"
          >
            <span class="download-text">立即下载</span>
          </div>
        </div>
      </div>
    </div>
  </vbw-dialog>
</template>

<script>
export default {
  data() {
    return {
      visible: false,
    };
  },
  methods: {
    onCancel() {
      this.visible = false;
    },
    onOpen() {
      this.visible = true;
    },
    onDownload() {
      // 下载文件 
      const a = document.createElement("a");
      const href =
        "https://obs-hncs.cucloud.cn/kanban/ai-business/AI%E5%95%86%E4%BC%81%E8%A7%86%E7%95%8C-v2.0.0-%E7%94%A8%E6%88%B7%E4%BD%BF%E7%94%A8%E6%89%8B%E5%86%8C.pdf";
      a.target = "_blank";
      a.href = href;
      a.download = "AI商企视界-v2.0.0-用户使用手册.pdf";
      a.click();
    },
  },
};
</script>

<style scoped lang="scss">
::v-deep .el-dialog {
  border-radius: 6px;
  &__header {
    border-radius: 6px;
    height: 40px;
    padding: 0;
    border-bottom: 0 solid #e7e9ea;
    background: #f6f7fe;
  }
  &__headerbtn {
    top: 24px;
  }
  &__body {
    padding: 0 48px;
    background: #f6f7fe;
    border-radius: 6px;
  }
}

.user-guide-wrapper {
  .user-guide-title {
    display: flex;
    align-items: center;
    gap: 16px;
    &-icon {
      width: 48px;
      height: 48px;
    }
    &-text {
      font-family: PingFangSC-Medium;
      font-weight: 400;
      font-size: 48px;
      color: #0052d9;
      letter-spacing: 0.84px;
      background: linear-gradient(270deg, #1890ff, #1ed1e7); /* 从下往上渐变 */
      -webkit-background-clip: text;
      -webkit-text-fill-color: transparent;
    }
  }

  .user-guide-content {
    font-family: PingFangSC-Medium;
    font-weight: 400;
    font-size: 32px;
    color: #0052d9;
    line-height: 1.5;
    padding: 24px 0 48px;
  }

  .user-guide-footer {
    padding: 0 0 82px 32px;
    display: flex;
    align-items: center;

    gap: 42px;
    &-picture {
      width: 314px;
      height: 234px;
    }
    &-download {
      .detail {
        margin-bottom: 24px;
        font-family: PingFangSC-Medium;
        font-weight: 400;
        font-size: 16px;
        color: #000000d9;
        line-height: 32px;
      }
      .download {
        display: flex;
        align-items: center;
        justify-content: center;
        gap: 8px;
        width: 214px;
        height: 54px;
        border-radius: 4px;
        background: #2d68f6;
        box-shadow: 0 5px 12px 0 #2d68f652;
        cursor: pointer;
        .download-text {
          font-family: PingFangSC-Medium;
          font-weight: 400;
          font-size: 16px;
          color: #ffffff;
          letter-spacing: 0.28px;
        }
        &::before {
          content: "";
          display: inline-block;
          width: 32px;
          height: 32px;
          background: url(../../../assets/images/layout/download.png) no-repeat center center;
          background-size: 100% 100%;
        }
      }
    }
  }
}
</style>
