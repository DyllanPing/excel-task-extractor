<template>
  <div class="agreement">
    <!-- 用户协议页面logo -->
    <div
      class="agreement-logo"
      v-if="!isApp"
    >
      <vbw-logo is-login />
      <div
        class="back"
        @click="onBack"
      >
        <img
          class="image"
          src="~@/assets/images/login/icon_back.png"
          alt="login"
        />
        <span>返回</span>
      </div>
    </div>
    <div class="agreement-content">
      <div v-html="htmlContent" />
    </div>
  </div>
</template>

<script>
import axios from "axios";
export default {
  name: "LoginAgreement",
  data() {
    return {
      htmlContent: null,
    };
  },
  computed: {
    // 获取标题
    title() {
      return process.env.VUE_APP_TITLE;
    },
    // 是否是app端调用
    isApp() {
      return this.$route.query.app;
    },
  },
  created() {
    axios.get("/html/agreement.html").then((response) => {
      this.htmlContent = response.data;
    });
  },
  methods: {
    /**
     * 返回
     */
    onBack() {
      this.$router.push({ path: "/login" });
    },
  },
};
</script>

<style scoped lang="scss">
.agreement {
  width: 100%;
  background: transparent url("~@/assets/images/login/sub_background.png") center/100% auto;
  position: relative;
  &-logo {
    caret-color: transparent;
    padding: 32px 56px 0 56px;
    display: flex;
    justify-content: space-between;
    align-items: center;
    .back {
      display: flex;
      align-items: center;
      cursor: pointer;
      .image {
        width: 24px;
        height: 24px;
        margin-right: 8px;
      }
      span {
        font-family: PingFangSC-Medium, serif;
        font-weight: 500;
        font-size: 18px;
        color: #2d68f6;
      }
    }
  }
  &-content {
    padding: 0 56px 32px;
    &__title {
      font-family: PingFangSC-SNaNpxibold, serif;
      font-weight: 600;
      font-size: 48px;
      letter-spacing: 4px;
      color: #0080e2;
      text-shadow: 0 2px 4px #ffffff80;
      padding: 24px 44px;
      text-align: center;
    }
    p {
      text-indent: 2em;
      color: #000000a6;
      font-size: 22px;
      font-weight: 400;
      line-height: 32px;
      letter-spacing: 1px;
      padding: 8px 0;
      word-break: break-all;
    }
    .subtitle {
      color: #000000d9;
      font-size: 22px;
      font-weight: 600;
      line-height: 64px;
      letter-spacing: 1px;
    }
  }
}
</style>
