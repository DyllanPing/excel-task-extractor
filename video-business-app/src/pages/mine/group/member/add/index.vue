<template>
  <!--添加成员-->
  <view class="add">
    <!--头部标题-->
    <vba-navbar text="添加成员" />
    <!--表单-->
    <u--form
      ref="form"
      labelPosition="top"
      :model="formInline"
      :rules="rules"
    >
      <!--手机号-->
      <u-form-item
        label="输入成员手机号（账户）添加"
        prop="userNames"
      >
        <u-input
          v-model="formInline.userNames"
          placeholder="请输入手机号/账号"
          border="none"
          placeholderStyle="color: rgba(34, 34, 34, 0.5);"
          fontSize="32rpx"
          color="rgba(34, 34, 34, 0.8)"
          clearable
          :maxlength="accountMaxLength"
        />
      </u-form-item>
      <!--用户权限-->
      <u-form-item
        label="定义新增用户权限（添加后可修改）"
        prop="permission"
      >
        <view
          class="add-permission"
          @click="onPicker"
        >
          <!--标签-->
          <text class="add-permission-label">用户权限</text>
          <!--值-->
          <view class="add-permission-value">
            <text class="text">{{ permissionName }}</text>
            <image
              src="/static/images/mine/group/icon_arrow.png"
              class="icon"
            />
          </view>
        </view>
      </u-form-item>
    </u--form>
    <!--确认-->
    <view class="add-operate">
      <vba-button
        text="确认"
        :loading="isWaiting"
        @click="onAddMember"
      />
    </view>
    <!--用户权限选择器-->
    <permission-picker
      ref="permissionPicker"
      @confirm="onConfirmPermission"
    />
  </view>
</template>

<script>
import { regEx ,  STATIC } from "@/utils/constant";
import { addMember } from "@/api/mine/group";
import { toast } from "@/plugins/message";
import PermissionPicker from "@/pages/mine/group/member/components/permission-picker/index.vue";
export default {
  name: "GroupMemberAdd",
  components: {
    PermissionPicker,
  },
  data() {
    return {
      // 表单
      formInline: {
        userNames: "",
        permissionLevel: "",
        groupId: "",
      },
      // 权限名称
      permissionName: "",
      // 是否等待中
      isWaiting: false,
      // 校验规则
      rules: {
        userNames: [
          {
            required: true,
            message: "请输入手机号/账号",
            trigger: ["blur", "change"],
          },
          // {
          //   pattern: regEx.phone,
          //   message: "请输入正确的手机号",
          //   trigger: ["blur", "change"],
          // },
        ],
      },
    };
  },
  computed: {
    // 选项
    options() {
      return this.$store.getters.permissionList.filter((item) => item.dictCode !== "0");
    },
    // 账号最大长度
    accountMaxLength() {
      return STATIC.ACCOUNT_MAX_LENGTH;
    },
  },
  onLoad(option) {
    this.formInline.groupId = option.groupId;
    this.formInline.permissionLevel = this.options[0].dictCode;
    this.permissionName = this.options[0].dictValue;
  },
  methods: {
    /**
     * 权限选择
     */
    onPicker() {
      this.$refs.permissionPicker.open();
    },
    /**
     * 添加成员
     */
    onAddMember() {
      if (this.isWaiting) return;
      this.$refs.form
        .validate()
        .then(() => {
          this.isWaiting = true;
          const params = {
            ...this.formInline,
            userNames: [this.formInline.userNames],
          };
          addMember(params)
            .then((res) => {
              toast(res.data);

              this.$tab.navigateBack(1);
            })
            .finally(() => {
              this.isWaiting = false;
            });
        })
        .catch(() => {});
    },
    /**
     * 选择用户权限
     * @param level 权限等级
     */
    onConfirmPermission(level) {
      this.formInline.permissionLevel = level.dictCode;
      this.permissionName = level.dictValue;
    },
  },
};
</script>

<style scoped lang="scss">
.add {
  width: 100%;
  height: 100%;
  position: relative;
  ::v-deep .u-form {
    width: 100%;
    padding: 16rpx 40rpx;
    box-sizing: border-box;
    &-item {
      margin-bottom: 24rpx;
      position: relative;
      &__body {
        padding: 0;
        &__left {
          width: 100% !important;
          margin-bottom: 16rpx !important;
          &__content__label {
            font-size: 24rpx;
            line-height: 36rpx;
            color: rgba(34, 34, 34, 0.6);
          }
        }
        &__right__message {
          position: absolute;
          bottom: -24rpx;
          font-size: 20rpx;
        }
        .u-input {
          height: 100rpx;
          background-color: #ffffff;
          border-radius: 8rpx;
          padding: 28rpx 32rpx !important;
          box-sizing: border-box;
        }
      }
    }
  }
  &-permission {
    width: 100%;
    height: 100rpx;
    background-color: #ffffff;
    border-radius: 8rpx;
    padding: 28rpx 32rpx;
    box-sizing: border-box;
    display: flex;
    align-items: center;
    justify-content: space-between;
    &-label {
      font-size: 32rpx;
      color: #222222;
      font-weight: 600;
    }
    &-value {
      max-width: calc(100% - 128rpx);
      height: 44rpx;
      display: flex;
      align-items: center;
      .text {
        font-size: 32rpx;
        color: rgba(34, 34, 34, 0.8);
      }
      .icon {
        width: 12rpx;
        height: 20rpx;
        margin-left: 8rpx;
      }
    }
  }
  &-operate {
    width: 100%;
    height: 128rpx;
    padding: 16rpx 40rpx;
    box-sizing: border-box;
    background: #ffffff;
    box-shadow: 0 0 10rpx 0 #0000000a;
    position: absolute;
    bottom: 0;
  }
}
</style>
