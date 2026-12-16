<template>
  <div class="download">
    <div class="download-content">
      <img
        class="big-logo"
        src="~@/assets/images/download/image_big_logo.png"
        alt="logo"
      />
      <vbw-logo is-login/>
      <el-button
        @click="onDownload"
        icon="el-icon-download"
        type="primary"
        size="medium"
      >
        点击下载
      </el-button>
    </div>
  </div>
</template>

<script>
import {getAppUrl} from "@/api/download";


export default {
  name: "Download",
  computed: {
    // 获取标题
    title() {
      return process.env.VUE_APP_TITLE
    },
    // 判断是否为安卓
    isAndroid() {
      return /android/.test(this.userAgent);
    },
    // 判断是否为苹果
    isApple() {
      return /iphone|ipad|ipod|ios/.test(this.userAgent);
    },
  },
  beforeCreate() {
    // 获取当前用户代理相关内容
    this.userAgent = navigator.userAgent.toLowerCase();
  },
  /**
   * 获取应用下载地址
   */
  methods: {
    getAppUrl() {
      getAppUrl().then(res => {
        window.location.href = res.data;
      })
    },
    /**
     * 下载
     */
    onDownload() {
      // 如果是苹果
      if (this.isApple) console.log('功能开发中')
      // 是安卓或者其他
      else this.getAppUrl()
    },
  },
}
</script>

<style scoped lang="scss">
.download {
  width: 100%;
  height: 100%;
  background: transparent url("~@/assets/images/download/background.png") center/100% 100% no-repeat;
  display: flex;
  justify-content: center;
  align-items: center;
  position: relative;
  &-content {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    .big-logo {
      width: 280px;
      height: 280px;
    }
    .vbw-logo {
      margin-bottom: 16px;
      margin-top: 70px;
    }

    ::v-deep .el-button {
      width: 260px;
      height: 41px;
      background: #2D68F6;
      box-shadow: 0 5px 12px 0 #2d68f652;
      border-radius: 10px;
      span {
        font-family: PingFangSC-Medium, serif;
        font-weight: 500;
        font-size: 16px;
        color: #FFFFFF;
      }
    }
  }
}
</style>
