<!--
 - @author likj36
 - @time 2024/8/26
 - @description 输入验证码页面
-->
<template>
  <view class="login-code">
    <vba-navbar background="transparent" />
    <view class="login-code-content">
      <view class="title">请输入验证码</view>
      <view class="desc">
        我们已经给手机号码
        <text class="phone">{{ maskPhone(phone) }}</text>
        发送了一个{{ inputSize }}位数的验证码，输入验证码即可登录
      </view>
      <!-- 六个数字的输入框 -->
      <view class="code-input">
        <!-- 输入框 -->
        <input
          id="code-input__input"
          :value="code"
          class="code-input__input"
          focus
          type="number"
          :maxlength="inputSize"
          @input="onInput"
          @focus="inputFocus"
          @blur="inputBlur"
        />

        <!-- 光标 -->
        <view
          v-if="cursorVisible"
          class="code-input__cursor"
          :style="{ left: codeCursorLeft[code.length] + 'px' }"
        />

        <!-- 输入框 - 组 -->
        <view
          id="code-input__list"
          class="code-input__list"
        >
          <view
            v-for="(item, index) in inputSize"
            :key="index + item"
            class="list-item"
          >
            <text class="list-item__text">
              {{ code[index] | codeFormat }}
            </text>
          </view>
        </view>
      </view>
      <view class="code">
        <text
          class="code-err"
          :style="{ opacity: isErr ? 1 : 0 }"
        >
          验证码输入有误，再确认一下吧！
        </text>
        <view
          class="code-desc"
          :class="{ 'code-active': count <= 0 }"
          @click="onGetCode"
        >
          重新获取
          <text v-if="count > 0">({{ count }}s)</text>
        </view>
      </view>
      <vba-button
        :disabled="code.length !== inputSize"
        text="立即登录"
        :loading="isLoading"
        @click="onLoginByPhone"
      />
    </view>
  </view>
</template>

<script>
import { aes, rsa } from "@/utils/cryption";
import { maskPhone } from "@/utils/common";
import { getPhoneCode } from "@/api/login";
import { STATIC } from "@/utils/constant";

export default {
  name: "LoginCode",
  data() {
    return {
      // 输入的验证码
      code: "",
      // 手机号码
      phone: "",
      // 倒计时
      count: 0,
      // 是否登录错误
      isErr: false,
      // 输入框光标是否显示
      cursorVisible: true,
      // 光标移动的距离数组
      codeCursorLeft: [],
      // 输入框个数
      inputSize: STATIC.PHONE_CODE_LENGTH,
      // 是否显示加载中
      isLoading: false,
    };
  },
  filters: {
    codeFormat(val) {
      return val || "";
    },
  },
  onLoad(option) {
    this.phone = aes.de(decodeURIComponent(option.phone));
    // 从登录页跳转进来，就执行倒计时
    this.countDown();
  },
  mounted() {
    this.getCodeCursorLeft();
  },
  methods: {
    maskPhone,
    /**
     * 获取元素信息
     * @param elm 选择器
     * @param isAll 是否返回所有
     * @param callback 回调
     */
    getElement(elm, isAll, callback) {
      // #ifndef H5
      uni
        .createSelectorQuery()
        .in(this)
        [isAll ? "selectAll" : "select"](elm)
        .boundingClientRect()
        .exec((data) => {
          callback(data[0]);
        });
      // #endif
      // #ifdef H5
      let elmArr = [];
      const result = [];
      if (isAll) elmArr = document.querySelectorAll(elm);
      else elmArr.push(document.querySelector(elm));
      for (let elm of elmArr) result.push(elm.getBoundingClientRect());
      callback(isAll ? result : result[0]);
      // #endif
    },
    /**
     * 获取光标在每一个box的left位置
     */
    getCodeCursorLeft() {
      // 获取父级框的位置信息
      this.getElement("#code-input__list", false, (parentElm) => {
        const parentLeft = parentElm.left;
        // 获取各个box信息
        this.getElement(".list-item", true, (elms) => {
          elms.forEach((elm) => {
            this.codeCursorLeft.push(elm.left - parentLeft + elm.width / 2);
          });
        });
      });
    },
    /**
     * 输入框输入变化的回调
     * @param e 事件对象
     */
    onInput(e) {
      let { value } = e.detail;
      this.cursorVisible = value.length < this.inputSize;
      this.code = value;
      this.inputSuccess(value);
    },
    /**
     * 输入完成回调
     * @param value 输入的值
     */
    inputSuccess(value) {
      if (value.length === this.inputSize) this.$emit("confirm", value);
    },
    /**
     * 输入聚焦
     */
    inputFocus() {
      this.cursorVisible = this.code.length < this.inputSize;
    },
    /**
     * 输入失去焦点
     */
    inputBlur() {
      this.cursorVisible = false;
    },
    /**
     * 获取验证码
     */
    onGetCode() {
      getPhoneCode(rsa.en(this.phone)).then((res) => {
        this.$message.toast(res.data);
        this.countDown();
      });
    },
    /**
     * 倒计时
     */
    countDown(count = 60) {
      const startTime = Date.now();
      this.count = count;
      const timer = setInterval(() => {
        const endTime = Date.now();
        const diffTime = endTime - startTime;
        const time = count - Math.floor(diffTime / 1000);
        if (time <= 0) {
          clearInterval(timer);
          this.count = 0;
        } else this.count = time;
      }, 1000);
    },
    /**
     * 手机号登录
     */
    onLoginByPhone() {
      this.isLoading = true;
      this.isErr = false;
      this.$store
        .dispatch("loginByPhone", {
          code: this.code,
          username: this.phone,
        })
        .catch(() => {
          this.isErr = true;
        })
        .finally(() => {
          this.isLoading = false;
        });
    },
  },
};
</script>

<style scoped lang="scss">
.login-code {
  width: 100vw;
  height: 100vh;
  background: transparent url("~@/static/images/login/background.png") center/100% 100%;
  &-content {
    padding: 0 64rpx 16rpx 64rpx;
    .title {
      margin-top: 80rpx;
      font-weight: 700;
      font-size: 56rpx;
      color: #0d0d0d;
    }
    .code-input {
      margin: 64rpx 0 32rpx 0;
      position: relative;
      width: 100%;
      box-sizing: border-box;
      &__input {
        height: 100%;
        width: 200vw;
        position: absolute;
        left: -100vw;
        z-index: 1;
        color: transparent;
        caret-color: transparent;
        background-color: rgba(0, 0, 0, 0);
      }
      &__cursor {
        position: absolute;
        top: 50%;
        transform: translateY(-50%);
        display: inline-block;
        width: 4rpx;
        height: 32rpx;
        animation-name: codeInputCursor;
        animation-duration: 0.8s;
        animation-iteration-count: infinite;
        z-index: 1;
        background-color: #436fff;
      }
      &__list {
        display: flex;
        justify-content: space-between;
        align-items: center;
        width: 100%;
        box-sizing: border-box;
        .list-item {
          position: relative;
          width: 90rpx;
          height: 112rpx;
          background: #ffffff;
          border-radius: 16rpx;
          display: flex;
          align-items: center;
          justify-content: center;
          &__text {
            position: absolute;
            top: 50%;
            left: 50%;
            transform: translate(-50%, -50%);
            font-size: 48rpx;
            color: #222222;
          }
        }
      }
    }
    .desc {
      font-weight: 400;
      font-size: 32rpx;
      color: #222222a6;
      margin-top: 20rpx;
      .phone {
        color: #436fff;
      }
    }
    .code {
      display: flex;
      align-items: center;
      justify-content: space-between;
      .code-err {
        font-weight: 400;
        font-size: 28rpx;
        color: #f01243;
      }
      .code-desc {
        margin: 32rpx 0;
        font-weight: 400;
        opacity: 0.5;
        font-size: 32rpx;
        color: #222222;
        text-align: right;
      }
      .code-active {
        color: #436fff;
        opacity: 1;
      }
    }
  }
}

@keyframes codeInputCursor {
  0% {
    opacity: 1;
  }
  100% {
    opacity: 0;
  }
}
</style>
