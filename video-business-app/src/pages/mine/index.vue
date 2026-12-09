<template>
  <view class="mine">
    <view class="header">
      <view
        class="user-pic"
        @click="onUploadProfilePic"
      >
        <image
          :src="profilePic"
          class="pic"
        />
        <image
          src="/static/images/mine/edit_pic.png"
          class="edit"
        />
      </view>
      <view class="user-info">
        <text class="phone">{{ phone }}</text>
        <text class="welcome">欢迎使用{{ systemName }}！</text>
      </view>
    </view>
    <view class="content">
      <view class="block">
        <view class="item resource"  @click="onToResourcePage">
          <image
            src="/static/images/mine-new/resource.png"
            class="icon"
          />
          <view class="info">
            <text class="title">资源包信息</text>
            <text class="desc">查看设备资源详情</text>
          </view>
        </view>
        <view class="item flow"      @click="onToStatistics">
          <image
            src="/static/images/mine-new/flow.png"
            class="icon"
          />
          <view class="info">
            <text class="title">人流分析</text>
            <text class="desc">人流情况实时了解</text>
          </view>
        </view>
      </view>
      <view class="list">
        <view
          class="item"
          @click="onToReport"
        >
          <view class="left">
            <image
              src="/static/images/mine/icon_statistics.png"
              class="icon"
            />
            <text class="text">经营报表</text>
          </view>
          <image
            src="/static/images/mine/icon_arrow_right.png"
            class="right"
          />
        </view>
        <view
          class="item"
          @click="onToPatrol"
        >
          <view class="left">
            <image
              src="/static/images/mine/icon_patrol.png"
              class="icon"
            />
            <text class="text">巡店管理</text>
          </view>
          <image
            src="/static/images/mine/icon_arrow_right.png"
            class="right"
          />
        </view>
        <view
          class="item"
          @click="onToGroup"
        >
          <view class="left">
            <image
              src="/static/images/mine/icon_group.png"
              class="icon"
            />
            <text class="text">分组管理</text>
          </view>
          <image
            src="/static/images/mine/icon_arrow_right.png"
            class="right"
          />
        </view>
        <view
          class="item"
          @click="onToLogout"
        >
          <view class="left">
            <image
              src="/static/images/mine/icon_logout.png"
              class="icon"
            />
            <text class="text">退出登录</text>
          </view>
          <image
            src="/static/images/mine/icon_arrow_right.png"
            class="right"
          />
        </view>
        <view
          v-if="isYunwangxiaowei"
          class="item"
          @click="onToPhonePage"
        >
          <view class="left">
            <image
              src="/static/images/mine/icon_phone.png"
              class="icon"
            />
            <text class="text">修改手机号</text>
          </view>
          <image
            src="/static/images/mine/icon_arrow_right.png"
            class="right"
          />
        </view>
        <view
          class="item"
          @click="onToPasswordPage"
        >
          <view class="left">
            <image
              src="/static/images/mine/icon_lock.png"
              class="icon"
            />
            <text class="text">修改密码</text>
          </view>
          <image
            src="/static/images/mine/icon_arrow_right.png"
            class="right"
          />
        </view>
      </view>
    </view>
    <LogoutPopup
      :show="show"
      @cancel="show = false"
      @confirm="onLogout"
      :duration="duration"
    />
  </view>
</template>

<script>
import LogoutPopup from "@/pages/mine/components/logout-popup";
import { mapGetters } from "vuex";
import { maskPhone } from "@/utils/common";
import { uploadProfilePic } from "@/api/mine";

export default {
  components: { LogoutPopup },
  data() {
    return {
      // 是否显示退出登录弹窗
      show: false,
      // 操作弹窗显示时间 ms
      duration: 300,
    };
  },
  computed: {
    ...mapGetters(["username", "profilePic", "isYunwangxiaowei"]),
    phone() {
      return maskPhone(this.username);
    },
    systemName() {
      return this.$store.state.system.systemName;
    },
  },
  watch: {
    show(val) {
      if (val) uni.hideTabBar();
      else {
        // 延时显示底部导航栏
        setTimeout(() => {
          uni.showTabBar();
        }, this.duration + 100);
      }
    },
  },
  onShow() {
    // 显示底部导航栏，解决因为快速点击导致导航栏消失的问题
    uni.showTabBar();
  },
  methods: {
    /**
     * 跳转到资源包信息页面
     */
    onToResourcePage() {
      this.$tab.navigateTo("/pages/mine/resource/index");
    },
    /**
     * 跳转到修改手机号页面
     */
    onToPhonePage() {
      this.$tab.navigateTo("/pages/mine/phone/index");
    },
    /**
     * 跳转到修改密码页面
     */
    onToPasswordPage() {
      this.$tab.navigateTo("/pages/mine/password/index");
    },
    /**
     * 跳转至人流分析页面
     */
    onToStatistics() {
      this.$tab.navigateTo("/pages/statistics/index");
    },
    /**
     * 跳转至巡店首页
     */
    onToPatrol() {
      this.$tab.navigateTo("/pages/patrol/index");
    },
    /**
     * 跳转至经营报表
     */
    onToReport() {
      this.$tab.navigateTo("/pages/report/index");
    },
    /**
     * 跳转至分组管理页面
     */
    onToGroup() {
      this.$tab.navigateTo("/pages/mine/group/index");
    },
    /**
     * 显示退出登录弹窗
     */
    onToLogout() {
      this.show = true;
    },
    /**
     * 退出登录
     */
    onLogout() {
      this.$store.dispatch("logout").then(() => {
        this.$tab.reLaunch("/pages/login/index");
      });
    },
    /**
     * 上传头像
     */
    onUploadProfilePic() {
      const supportExtname = [".png", ".jpg", ".jpeg"];
      // 选取图片
      uni.chooseImage({
        count: 1,
        extension: supportExtname,
        success: (res) => {
          // 1. 获取图片信息，获取图片拓展名，获取图片大小
          const { name, size, path } = res.tempFiles[0];
          // #ifdef H5
          const extname = name.substring(name.lastIndexOf("."));
          // #endif
          // #ifdef APP-PLUS
          const extname = path.substring(path.lastIndexOf("."));
          // #endif
          if (size > 1024 * 1024 * 10) {
            this.$message.toast("上传图像大小超过10M，请重新上传");
            return;
          }
          if (!supportExtname.includes(extname.toLowerCase())) {
            this.$message.toast("上传图像格式错误，请重新上传");
            return;
          }
          // 获取图片路径
          uploadProfilePic(res.tempFilePaths[0]).then(() => {
            this.$store.dispatch("getUserInfo", false);
          });
        },
      });
    },
  },
};
</script>

<style lang="scss">
.mine {
  width: 100vw;
  height: 100%;
  background: transparent url("~@/static/images/mine/background.png") center/100% 100%;
  padding-top: var(--status-bar-height) ;
  display: flex;
  flex-direction: column;
  .header {
    width: 100%;
    display: flex;
    align-items: center;
    padding: 32rpx 40rpx 64rpx 40rpx;
    column-gap: 16rpx;
    .user-info,
    .user-pic {
      display: flex;
      flex-direction: column;
    }
    .user-info {
      .phone {
        font-weight: 500;
        font-size: 48rpx;
        color: #0d0d0d;
      }
      .welcome {
        opacity: 0.6;
        font-weight: 500;
        font-size: 24rpx;
        color: #0d0d0d;
      }
    }
    .user-pic {
      position: relative;
      .pic {
        width: 120rpx;
        height: 120rpx;
        border-radius: 50%;
      }
      .edit {
        width: 32rpx;
        height: 32rpx;
        position: absolute;
        bottom: 0;
        left: 0;
      }
    }
  }
  .content {
    flex: 1;
    width: 100%;
    // background: #ffffff80;
    box-shadow: inset 0 0 0 0 #ffffff;
    border-radius: 32rpx 32rpx 0 0;
    padding: 0 40rpx;
    .block{
      display: flex;
      column-gap: 22rpx;
      padding-bottom: 28rpx;
      .item{
        display: flex;
        align-items: center;
        justify-content: center;
        width: 50%;
        height: 136rpx;
        background: #ffffff;
        border-radius: 8px;
        column-gap: 16rpx;
        .icon{
          width: 80rpx;
          height: 60rpx;
        }
        .info{
          display: flex;
          flex-direction: column;
          .title{
            font-weight: 500;
            font-size: 28rpx;
            color: #0d0d0d;
          }
          .desc{
            font-weight: 400;
            font-size: 22rpx;
            color: #0d0d0d;
          }
        }
      }
    }
    .list {
      width: 100%;
      background: #ffffff;
      border: 2rpx solid #ffffff;
      border-radius: 16rpx;
      .item {
        display: flex;
        align-items: center;
        justify-content: space-between;
        padding: 24rpx 40rpx;
        .left {
          display: flex;
          align-items: center;
          .icon {
            width: 64rpx;
            height: 64rpx;
            margin-right: 20rpx;
            &--phone {
              display: flex;
              align-items: center;
              justify-content: center;
            }
          }
          .text {
            font-weight: 400;
            font-size: 28rpx;
            color: #0d0d0d;
          }
        }
        .right {
          width: 20rpx;
          height: 28rpx;
        }
        &:active {
          background-color: rgba(197, 202, 216, 0.2);
        }
      }
    }
  }
}
</style>
