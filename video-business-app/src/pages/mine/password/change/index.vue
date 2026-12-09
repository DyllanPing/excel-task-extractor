<!--
 - @author likj36
 - @time 2024/8/28
 - @description 修改密码
-->
<template>
  <view class="mine-password-change">
    <vba-navbar text="修改密码" />
    <view class="content">
      <view class="text">新密码</view>
      <u-form
        :model="changeForm"
        :rules="changeRules"
        ref="changeForm"
      >
        <u-form-item prop="password">
          <view class="input">
            <vba-input
              ref="vbaInput"
              v-model="changeForm.password"
              type="password"
              placeholder="请输入密码"
            />
            <view class="tips">长度8-{{ PASSWORD_MAX_LENGTH }}字符，需为大小写字母、数字和特殊字符的组合</view>
          </view>
        </u-form-item>
        <u-form-item prop="againPassword">
          <view class="input">
            <vba-input
              ref="vbaInput"
              v-model="changeForm.againPassword"
              type="password"
              placeholder="请输入确认密码"
            />
            <view class="tips">长度8-{{ PASSWORD_MAX_LENGTH }}字符，需为大小写字母、数字和特殊字符的组合</view>
          </view>
        </u-form-item>
      </u-form>
      <vba-button
        text="确认"
        @click="onChangePassword"
        :loading="isLoading"
      />
    </view>
  </view>
</template>

<script>
import { mapGetters } from "vuex";
import { maskPhone } from "@/utils/common";
import { regEx, STATIC } from "@/utils/constant";

export default {
  name: "MinePasswordChange",
  data() {
    return {
      // form表单
      changeForm: {
        // 验证码
        code: "",
        // 密码
        password: "",
        // 确认密码
        againPassword: "",
      },
      // 提交加载
      isLoading: false,
      // 密码最大长度
      PASSWORD_MAX_LENGTH: STATIC.PASSWORD_MAX_LENGTH,
      // 表单验证规则
      changeRules: {
        code: [
          {
            required: true,
            message: "请输入验证码",
            trigger: ["blur", "change"],
          },
        ],
        password: [
          {
            required: true,
            message: "请输入新密码",
            trigger: ["blur", "change"],
          },
          {
            pattern: regEx.password,
            message: "新密码不符合要求",
            trigger: ["blur", "change"],
          },
        ],
        againPassword: [
          {
            required: true,
            message: "请输入确认密码",
            trigger: ["blur", "change"],
          },
          {
            validator: (rule, value, callback) => {
              if (value !== this.changeForm.password) return callback(new Error("两次密码输入不一致，请重新输入"));
              return callback();
            },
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
  onLoad(option) {
    this.changeForm.code = option.code;
  },
  methods: {
    /**
     * 修改密码
     */
    onChangePassword() {
      this.$refs.changeForm
        .validate()
        .then(() => {
          this.isLoading = true;
          this.$store
            .dispatch("updatePassword", {
              ...this.changeForm,
              username: this.username,
            })
            .then((res) => {
              this.$message.toast(res.date);
              // 返回个人中心页
              this.$tab.navigateBack(3);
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
.mine-password-change {
  .content {
    padding: 48rpx 64rpx 0 64rpx;
    .text {
      font-size: 32rpx;
      color: #1e2128;
    }
    .u-form {
      .input {
        display: flex;
        flex-direction: column;
        width: 100%;
        .tips {
          margin-top: 16rpx;
          opacity: 0.3;
          font-size: 24rpx;
          color: #222222;
        }
      }
    }
  }
}
</style>
