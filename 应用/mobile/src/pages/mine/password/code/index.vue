<!--
 - @author likj36
 - @time 2024/8/28
 - @description 填写验证码页面
-->
<template>
  <view class="mine-password-code">
    <vba-navbar text="手机号安全验证" />
    <view class="content">
      <view class="text">
        请使用手机
        <text class="phone">{{ phone }}</text>
        获取验证码短信
      </view>
      <u-form
        :model="codeForm"
        :rules="codeRules"
        ref="codeForm"
      >
        <u-form-item prop="code">
          <vba-input
            ref="vbaInput"
            v-model="codeForm.code"
            type="code"
            placeholder="请输入验证码"
          />
        </u-form-item>
      </u-form>
      <vba-button
        :loading="isLoading"
        text="确认"
        @click="onToChangePage"
      />
    </view>
  </view>
</template>

<script>
import { mapGetters } from "vuex";
import { maskPhone } from "@/utils/common";
import { regEx, STATIC } from "@/utils/constant";

export default {
  name: "MinePasswordCode",
  data() {
    return {
      codeForm: {
        code: "",
      },
      isLoading: false,
      codeRules: {
        code: [
          {
            required: true,
            message: "请输入验证码",
            trigger: ["blur", "change"],
          },
          {
            pattern: regEx.phoneCode,
            message: `请输入${STATIC.PHONE_CODE_LENGTH}位数字验证码`,
            trigger: ["blur", "change"],
          },
        ],
      },
    };
  },
  computed: {
    ...mapGetters(["username"]),
    phone() {
      return maskPhone(this.username);
    },
  },
  mounted() {
    this.$refs.vbaInput.sendCode();
  },
  methods: {
    /**
     * 跳转到修改密码页面
     */
    onToChangePage() {
      this.$refs.codeForm
        .validate()
        .then(() => {
          this.isLoading = true;
          this.$store
            .dispatch("checkCode", {
              code: this.codeForm.code,
              username: this.username,
            })
            .then(() => {
              this.$tab.navigateTo(`/pages/mine/password/change/index?code=${this.codeForm.code}`);
            })
            .finally(() => {
              this.isLoading = false;
            });
        })
        .catch((err) => {
          console.log(err);
        });
    },
  },
};
</script>

<style scoped lang="scss">
.mine-password-code {
  .content {
    padding: 48rpx 64rpx 0 64rpx;
    .text {
      font-size: 32rpx;
      color: #1e2128;
      .phone {
        color: #436fff;
      }
    }
    .u-form {
      margin: 48rpx 0 66rpx 0;
    }
  }
}
</style>
