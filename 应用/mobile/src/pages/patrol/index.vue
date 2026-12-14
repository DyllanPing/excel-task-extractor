<template>
  <view class="patrol">
    <view class="patrol-header">
      <view class="patrol-header__content">
        <view class="patrol-header__title-row">
          <image
            src="/static/images/components/navbar_back.png"
            class="patrol-header__back"
            @click="onBack"
          />
          <text class="patrol-header__title">计划巡店</text>
          <view
            v-if="currentRoleLabel"
            class="patrol-header__role"
            @click="onOpenRolePicker"
          >
            <text class="patrol-header__role-text">{{ currentRoleLabel }}</text>
            <view class="patrol-header__arrow" />
          </view>
        </view>
        <text class="patrol-header__subtitle"
          >标准化巡检，提升门店运营质量</text
        >
      </view>
    </view>

    <view class="patrol-body">
      <view class="menu">
        <view
          v-for="item in roleMenuList"
          :key="item.key"
          class="menu-item"
          @click="onMenuClick(item)"
        >
          <image
            class="menu-icon"
            :src="item.image"
            mode="aspectFit"
          />
          <text class="menu-text">{{ item.title }}</text>
        </view>
      </view>
    </view>

    <u-popup
      :show="rolePickerVisible"
      mode="bottom"
      round="16"
      @close="rolePickerVisible = false"
    >
      <view class="role-picker">
        <view class="role-picker__header">
          <text class="role-picker__title">切换角色</text>
          <text
            class="role-picker__cancel"
            @click="rolePickerVisible = false"
          >
            取消
          </text>
        </view>
        <view class="role-picker__list">
          <view
            v-if="adminIdentities.length"
            class="role-picker__section"
          >
            <text class="role-picker__section-title">企业管理员</text>
            <view
              v-for="item in adminIdentities"
              :key="item.id"
              class="role-picker__item"
              :class="{ active: isCurrentIdentity(item) }"
              @click="onSelectRole(item)"
            >
              <view class="role-picker__item-main">
                <text class="role-picker__item-name">{{
                  getRoleLabel(item)
                }}</text>
                <text
                  v-if="item.enterpriseName"
                  class="role-picker__item-store"
                >
                  {{ item.enterpriseName }}
                </text>
              </view>
              <u-icon
                v-if="isCurrentIdentity(item)"
                name="checkmark"
                color="#436fff"
                size="18"
              />
            </view>
          </view>

          <view
            v-if="invitedIdentities.length"
            class="role-picker__section"
          >
            <text class="role-picker__section-title">被邀请身份</text>
            <view
              v-for="item in invitedIdentities"
              :key="item.id"
              class="role-picker__item"
              :class="{ active: isCurrentIdentity(item) }"
              @click="onSelectRole(item)"
            >
              <view class="role-picker__item-main">
                <text class="role-picker__item-name">{{
                  getRoleLabel(item)
                }}</text>
                <text
                  v-if="item.enterpriseName || item.storeName"
                  class="role-picker__item-store"
                >
                  {{
                    item.enterpriseName
                      ? item.storeName
                        ? `${item.enterpriseName} · ${item.storeName}`
                        : item.enterpriseName
                      : item.storeName
                  }}
                </text>
              </view>
              <u-icon
                v-if="isCurrentIdentity(item)"
                name="checkmark"
                color="#436fff"
                size="18"
              />
            </view>
          </view>
        </view>
      </view>
    </u-popup>
  </view>
</template>

<script>
import {
  getIdentityList,
  switchIdentity,
  checkStoreSwitch,
} from "@/api/patrol";
import { toast, loading, closeLoading } from "@/plugins/message";

const PATROL_IDENTITY_KEY = "patrolIdentity";

const ROLE_NAME_MAP = {
  admin: "巡店管理员",
  inspector: "巡检员",
  store_manager: "门店员工",
};

export default {
  name: "Patrol",
  data() {
    return {
      identityList: [],
      currentIdentity: null,
      rolePickerVisible: false,
      roleSwitching: false,
      menuList: [
        {
          key: "remote",
          title: "远程巡店",
          path: "/pages/patrol/patrol-equipment-list/index",
          image: "/static/images/patrol/remote.webp",
        },
        {
          key: "onsite",
          title: "现场巡店",
          path: "/pages/patrol/patrol-store-list/index",
          image: "/static/images/patrol/local.webp",
        },
        {
          key: "todo",
          title: "待办单",
          path: "/pages/patrol/patrol-todo/index",
          image: "/static/images/patrol/order.webp",
        },
        {
          key: "record",
          title: "巡店记录",
          path: "/pages/patrol/patrol-records/index",
          image: "/static/images/patrol/patrol_list.webp",
        },
        {
          key: "image",
          title: "图片中心",
          path: "/pages/patrol/patrol-images/index",
          image: "/static/images/patrol/image.webp",
        },
      ],
    };
  },
  computed: {
    currentRoleLabel() {
      const role = this.getRoleLabel(this.currentIdentity);
      const enterpriseName = this.currentIdentity?.enterpriseName;
      if (role && enterpriseName) return `${role} · ${enterpriseName}`;
      return role || enterpriseName || "";
    },
    adminIdentities() {
      return this.identityList.filter(
        (item) => item?.inspectionRole === "admin"
      );
    },
    invitedIdentities() {
      return this.identityList.filter(
        (item) => item?.inspectionRole && item.inspectionRole !== "admin"
      );
    },
    roleMenuList() {
      return this.menuList.filter(item => {
        if(item.key === "remote" || item.key === "onsite") {
          return this.currentIdentity?.inspectionRole == "admin" || this.currentIdentity?.inspectionRole == "inspector";
        }
        return true;
      });
    },
  },
  onShow() {
    this.fetchIdentityList();
  },
  methods: {
    onBack() {
      this.$tab.navigateBack();
    },

    getRoleLabel(item) {
      if (!item) return "";
      return (
        item.roleName ||
        ROLE_NAME_MAP[item.inspectionRole] ||
        item.inspectionRole ||
        ""
      );
    },

    isCurrentIdentity(item) {
      if (!item?.id || !this.currentIdentity?.id) return false;
      return String(item.id) === String(this.currentIdentity.id);
    },

    buildSwitchPayload(item) {
      return { roleRecordId: item?.id };
    },

    async fetchIdentityList() {
      try {
        const res = await getIdentityList();
        const list = Array.isArray(res?.data) ? res.data : [];
        this.identityList = list;
        this.restoreCurrentIdentity(list);
      } catch (e) {
        this.identityList = [];
      }
    },

    restoreCurrentIdentity(list) {
      if (!list.length) {
        this.currentIdentity = null;
        uni.removeStorageSync(PATROL_IDENTITY_KEY);
        return;
      }

      let cached = null;
      try {
        cached = uni.getStorageSync(PATROL_IDENTITY_KEY) || null;
      } catch (e) {
        cached = null;
      }

      let matched = null;
      if (cached?.id) {
        matched =
          list.find((item) => String(item.id) === String(cached.id)) || null;
      }
      this.setCurrentIdentity(matched || list[0]);
    },

    setCurrentIdentity(identity) {
      this.currentIdentity = identity || null;
      if (identity) {
        uni.setStorageSync(PATROL_IDENTITY_KEY, identity);
      } else {
        uni.removeStorageSync(PATROL_IDENTITY_KEY);
      }
    },

    onOpenRolePicker() {
      if (!this.identityList.length || this.roleSwitching) return;
      this.rolePickerVisible = true;
    },

    async onSelectRole(item) {
      if (!item || this.isCurrentIdentity(item)) {
        this.rolePickerVisible = false;
        return;
      }
      if (this.roleSwitching) return;

      const payload = this.buildSwitchPayload(item);
      if (payload.roleRecordId == null || payload.roleRecordId === "") {
        toast("身份信息不完整，无法切换");
        return;
      }

      this.roleSwitching = true;
      loading("切换中...");
      try {
        // const canSwitch = await this.validateStoreSwitch(item);
        // if (!canSwitch) {
        //   toast("该员工在门店下还有未处理工单");
        //   return;
        // }

        const res = await switchIdentity(payload);
        const nextIdentity =
          res?.data && typeof res.data === "object" ? res.data : item;
        this.setCurrentIdentity(nextIdentity);
        this.rolePickerVisible = false;
      } catch (e) {
        // 错误提示由 request 统一处理
      } finally {
        this.roleSwitching = false;
        closeLoading();
      }
    },

    /**
     * 切换前校验是否有未处理工单
     * 有门店上下文时调用 checkStoreSwitch；无门店则直接允许切换
     */
    async validateStoreSwitch(target) {
      const storeId = this.currentIdentity?.storeId || target?.storeId;
      const userId = this.currentIdentity?.userId || target?.userId;
      if (!storeId || !userId) return true;

      const res = await checkStoreSwitch({ storeId, userId });
      return res?.data !== false;
    },

    onMenuClick(item) {
      if (!item?.path) return;
      // 远程巡店进入摄像头列表，现场巡店进入门店列表
      if (item.key === "remote" || item.key === "onsite") {
        const title = encodeURIComponent(item.title || "");
        this.$tab.navigateTo(
          `${item.path}?title=${title}&type=${item.key}`
        );
        return;
      }
      // 待办单携带当前巡店身份，供列表按角色展示 tab / 权限
      if (item.key === "todo") {
        const inspectionRole =
          this.currentIdentity?.inspectionRole || "";
        const query = inspectionRole
          ? `?inspectionRole=${encodeURIComponent(inspectionRole)}`
          : "";
        this.$tab.navigateTo(`${item.path}${query}`);
        return;
      }
      this.$tab.navigateTo(item.path);
    },
  },
};
</script>

<style lang="scss" scoped>
.patrol {
  min-height: 100vh;
  box-sizing: border-box;
  background-color: #f5f7fa;
  padding-bottom: calc(var(--window-bottom) + 24rpx);

  .patrol-header {
    width: 100%;
    height: 286rpx;
    box-sizing: border-box;
    padding: calc(var(--status-bar-height) + 50rpx) 44rpx 0;
    background-image: url("/static/images/patrol/patrol-bg.webp");
    background-repeat: no-repeat;
    background-position: center top;
    background-size: 100% 260rpx;

    &__content {
      position: relative;
      z-index: 1;
    }

    &__title-row {
      display: flex;
      align-items: center;
    }

    &__back {
      width: 48rpx;
      height: 48rpx;
      margin-right: 16rpx;
      flex-shrink: 0;
    }

    &__title {
      color: #101318;
      font-size: 42rpx;
      font-weight: 600;
      line-height: 60rpx;
      flex-shrink: 0;
    }

    &__role {
      height: 52rpx;
      margin-left: 20rpx;
      padding: 0 18rpx;
      border-radius: 26rpx;
      background: rgba(255, 255, 255, 0.88);
      box-shadow: 0 4rpx 12rpx rgba(30, 33, 40, 0.06);
      color: #272b32;
      font-size: 26rpx;
      line-height: 52rpx;
      display: flex;
      align-items: center;
      min-width: 0;
      overflow: hidden;

      &-text {
        flex: 1;
        min-width: 0;
        overflow: hidden;
        white-space: nowrap;
        text-overflow: ellipsis;
      }
    }

    &__arrow {
      width: 0;
      height: 0;
      margin-left: 10rpx;
      flex-shrink: 0;
      border-left: 8rpx solid transparent;
      border-right: 8rpx solid transparent;
      border-top: 10rpx solid #15181d;
    }

    &__subtitle {
      display: block;
      margin-top: 4rpx;
      color: #747b87;
      font-size: 26rpx;
      line-height: 40rpx;
    }
  }

  .patrol-body {
    .menu {
      display: grid;
      grid-template-columns: repeat(3, 1fr);
      flex-wrap: wrap;
      padding: 54rpx 36rpx 0;
      row-gap: 58rpx;

      .menu-item {
        display: flex;
        flex-direction: column;
        align-items: center;

        .menu-icon {
          width: 120rpx;
          height: 120rpx;
          display: block;
        }

        .menu-text {
          margin-top: 14rpx;
          font-weight: 500;
          color: #252a32;
          line-height: 42rpx;
          text-align: center;
        }
      }
    }
  }
}

.role-picker {
  padding: 32rpx 32rpx calc(32rpx + env(safe-area-inset-bottom));

  &__header {
    position: relative;
    display: flex;
    align-items: center;
    justify-content: center;
    margin-bottom: 16rpx;
  }

  &__title {
    font-size: 32rpx;
    font-weight: 600;
    color: #1e2128;
    line-height: 44rpx;
  }

  &__cancel {
    position: absolute;
    right: 0;
    top: 0;
    font-size: 28rpx;
    color: #747b87;
    line-height: 44rpx;
  }

  &__list {
    max-height: 60vh;
    overflow-y: auto;
  }

  &__section {
    & + & {
      margin-top: 12rpx;
      padding-top: 12rpx;
      border-top: 1rpx solid #eef0f3;
    }
  }

  &__section-title {
    display: block;
    padding: 12rpx 8rpx 4rpx;
    font-size: 24rpx;
    color: #8a9099;
    line-height: 34rpx;
  }

  &__item {
    display: flex;
    align-items: center;
    justify-content: space-between;
    min-height: 96rpx;
    padding: 20rpx 8rpx;
    border-bottom: 1rpx solid #eef0f3;

    &:last-child {
      border-bottom: none;
    }

    &.active {
      .role-picker__item-name {
        color: #436fff;
      }
    }
  }

  &__item-main {
    display: flex;
    flex-direction: column;
    flex: 1;
    min-width: 0;
    padding-right: 24rpx;
  }

  &__item-name {
    font-size: 30rpx;
    color: #1e2128;
    line-height: 42rpx;
  }

  &__item-store {
    margin-top: 4rpx;
    font-size: 24rpx;
    color: #8a9099;
    line-height: 34rpx;
  }
}
</style>
