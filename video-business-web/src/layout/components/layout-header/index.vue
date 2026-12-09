<template>
  <el-header>
    <!--  菜单头部   -->
    <div
      class="menu-header"
      :class="{ 'header-active-down': isDownMenu }"
      v-if="isDownMenu"
    >
      <div class="header-left">
        <!--   标题  -->
        <vbw-logo />
        <!--   菜单  -->
        <div
          class="menu"
          v-for="(item, index) in routes"
          :key="index"
        >
          <div
            v-if="!item.hidden"
            class="menu-item"
            @click="onToCurrentPath(item.children[0].path)"
            :class="{ 'menu-active-item': judgeActive(item) }"
          >
            {{ item.children[0].meta.title }}
            <div
              class="selected-line"
              v-if="judgeActive(item)"
            />
          </div>
        </div>
      </div>
      <!-- 用户信息 -->
      <div class="user-info">
        <!--  -->
        <img
          @click="handleShowGuide"
          class="user-guide"
          src="@/assets/images/layout/doc.png"
          alt="头像"
        />
        <!-- 用户信息 -->
        <img
          class="avatar"
          src="@/assets/images/layout/user.png"
          alt="头像"
        />
        <div
          class="info"
          @click="toggleDropdown"
        >
          <span class="name">{{ phone }}</span>
          <i class="el-icon-caret-bottom" />
        </div>
        <el-card
          v-show="dropdownVisible"
          ref="dropdownCard"
        >
          <!-- 多企业时：显示当前身份 + 切换身份 -->
          <div
            v-if="hasMultipleOwners"
            class="current-identity"
          >
            <i class="el-icon-office-building" />
            <span class="identity-label">当前身份：</span>
            <span class="identity-text">{{ currentOwnerText }}</span>
          </div>
          <div
            class="operate"
            v-if="hasMultipleOwners"
            @click="onSwitchOwner"
          >
            <i class="el-icon-refresh" />
            切换身份
          </div>
          <div
            class="operate"
            v-if="!isAdmin && !isCityAccount"
            @click="onSetting"
          >
            系统管理
          </div>
          <div
            class="operate"
            @click="onLoginOut"
          >
            退出登录
          </div>
        </el-card>
      </div>
      <img
        class="up-icon"
        src="@/assets/images/layout/menu_up.png"
        alt="图标"
        v-if="isAdminHome"
        @click="isDownMenu = false"
      />
    </div>
    <!--  大屏头部 -->
    <div
      class="screen-header"
      :class="{ 'screen-active-up': !isDownMenu }"
      v-else
    >
      <img
        class="down-icon"
        src="@/assets/images/layout/menu_down.png"
        alt="图标"
        v-if="isAdminHome"
        @click="isDownMenu = true"
      />
    </div>
    <!-- 企业选择弹窗 -->
    <el-dialog
      title="请选择企业"
      :visible.sync="showOwnerDialog"
      width="420px"
      :close-on-click-modal="false"
      :close-on-press-escape="false"
      :show-close="false"
      append-to-body
      custom-class="admin-select-dialog"
      @close="onDialogClose"
    >
      <div
        v-loading="ownerListLoading"
        class="admin-select-list"
      >
        <div
          v-for="item in ownerList"
          :key="item.id"
          class="admin-select-item"
          :class="{ 'is-active': localSelectedOwnerId === item.id }"
          @click="onSelectOwner(item)"
        >
          <div class="admin-select-item__main">
            <div class="admin-select-item__name">
              {{ item.enterpriseName || item.roleName || "企业" + item.enterpriseId }}
            </div>
            <div
              v-if="item.roleName"
              class="admin-select-item__role"
            >
              {{ item.roleName }}
            </div>
          </div>
          <i
            v-if="localSelectedOwnerId === item.id"
            class="el-icon-check"
          />
        </div>
        <el-empty
          v-if="!ownerListLoading && ownerList.length === 0"
          description="暂无可选企业"
        />
      </div>
      <div slot="footer">
        <el-button
          type="primary"
          :loading="switchLoading"
          :disabled="!localSelectedOwnerId"
          @click="onConfirmSwitch"
        >
          确定
        </el-button>
      </div>
    </el-dialog>
  </el-header>
</template>

<script>
import { mapGetters } from "vuex";
import { maskPhone } from "@/utils/common";
export default {
  name: "LayoutHeader",
  data() {
    return {
      //是否下移头部菜单
      isDownMenu: true,
      // 本地选中的企业 id
      localSelectedOwnerId: "",
      // 下拉菜单是否可见
      dropdownVisible: false,
    };
  },
  computed: {
    // 系统标题
    title() {
      return process.env.VUE_APP_TITLE;
    },
    // 路由
    ...mapGetters(["routes", "username", "isAdmin" , "isCityAccount"]),
    // 用户脱敏手机号
    phone() {
      return maskPhone(this.$store.state.user.username);
    },
    // 当前路由
    defaultActive() {
      return this.$route.path;
    },
    // 判断是否为显示大屏
    isAdminHome() {
      return this.$route.meta.isScreen;
    },
    // 企业列表
    ownerList() {
      return this.$store.state.user.ownerList;
    },
    // 选中的企业 id
    selectedOwnerId() {
      return this.$store.state.user.selectedOwnerId;
    },
    // 是否存在多个企业
    hasMultipleOwners() {
      return Array.isArray(this.ownerList) && this.ownerList.length > 1;
    },
    // 当前选中的企业对象
    currentOwner() {
      if (!this.hasMultipleOwners) return null;
      // 优先按 selectedOwnerId 匹配，未选中则默认第一条
      const match = this.ownerList.find((x) => x.id === this.selectedOwnerId);
      return match || this.ownerList[0] || null;
    },
    // 当前身份展示文本
    currentOwnerText() {
      if (!this.currentOwner) return "";
      const { enterpriseName, roleName, enterpriseId } = this.currentOwner;
      if (enterpriseName) {
        return roleName ? `${enterpriseName}-${roleName}` : enterpriseName;
      }
      return roleName || `企业${enterpriseId || ""}`;
    },
    // 弹窗相关 state
    showOwnerDialog() {
      return this.$store.state.user.showOwnerDialog;
    },
    ownerListLoading() {
      return this.$store.state.user.ownerListLoading;
    },
    switchLoading() {
      return this.$store.state.user.switchLoading;
    },
  },
  watch: {
    showOwnerDialog(val) {
      if (val) {
        // 优先恢复上次选中的企业，未选过时默认选中第一项
        if (this.selectedOwnerId && this.ownerList.some((x) => x.id === this.selectedOwnerId)) {
          this.localSelectedOwnerId = this.selectedOwnerId;
        } else if (this.ownerList.length > 0) {
          this.localSelectedOwnerId = this.ownerList[0].id;
        } else {
          this.localSelectedOwnerId = "";
        }
      } else {
        this.localSelectedOwnerId = "";
      }
    },
    // 大屏模式切换：收起菜单为进入大屏，展开菜单为退出大屏
    isDownMenu: {
      immediate: true,
      handler(val) {
        this.$eventBus.$emit("layout::header::isDownMenu", val);
      },
    },
    // 离开大屏首页时恢复菜单，避免再次进入状态不同步
    isAdminHome(val) {
      if (!val) {
        this.isDownMenu = true;
      }
    },
  },
  mounted() {
    document.addEventListener("click", this.handleClickOutside);
  },
  beforeDestroy() {
    document.removeEventListener("click", this.handleClickOutside);
  },
  methods: {
    toggleDropdown() {
      this.dropdownVisible = !this.dropdownVisible;
    },
    handleClickOutside(e) {
      if (!this.$refs.dropdownCard) return;
      const card = this.$refs.dropdownCard.$el;
      if (card && !card.contains(e.target)) {
        // 点击的不是下拉卡片本身
        const info = this.$el.querySelector(".info");
        if (info && !info.contains(e.target)) {
          this.dropdownVisible = false;
        }
      }
    },
    /**
     * 跳转至选中路由
     * @param path 路径
     */
    onToCurrentPath(path) {
      this.$router.push(path);
    },
    /**
     * 退出登录
     */
    onLoginOut() {
      this.dropdownVisible = false;
      this.$confirm("确定退出登录吗？", "提示", {
        confirmButtonText: "确定",
        cancelButtonText: "取消",
        type: "warning",
      }).then(() => {
        this.$store.dispatch("logout").then(() => {
          window.location.reload();
        });
      });
    },
    /**
     * 判断菜单是否选择
     * @param item 选择菜单
     * @returns {boolean}
     */
    judgeActive(item) {
      const current = this.defaultActive;
      return item.children.some((i) => {
        if (!i.path) return false;
        return current === i.path || current.indexOf(`${i.path}/`) === 0;
      });
    },
    /**
     * 系统设置
     */
    onSetting() {
      this.dropdownVisible = false;
      this.$emit("setting");
    },

    handleShowGuide() {
      this.$emit("guide");
    },
    /**
     * 切换身份：重置 hasSelectedOwner 并显示选择弹窗
     */
    onSwitchOwner() {
      this.dropdownVisible = false;
      this.$store.commit("SET_HAS_SELECTED_OWNER", false);
      this.$store.dispatch("fetchOwnerList", true);
    },
    onSelectOwner(item) {
      this.localSelectedOwnerId = item.id;
    },
    onConfirmSwitch() {
      if (!this.localSelectedOwnerId) return;
      this.$store.dispatch("switchOwner", this.localSelectedOwnerId);
    },
    onDialogClose() {
      this.localSelectedOwnerId = "";
      this.$store.commit("SET_SHOW_OWNER_DIALOG", false);
    },
  },
};
</script>

<style scoped lang="scss">
.el-header {
  height: 78px !important;
  background: #ffffff33;
  padding: 0;
  position: relative;
  z-index: 999;
  backdrop-filter: blur(6px);
  .header-active-down {
    animation: slideDown 0.5s forwards;
  }
  .menu-header {
    height: 100%;
    padding: 0 24px 0 47px;
    display: flex;
    align-items: center;
    justify-content: space-between;
    position: relative;
    &:hover .up-icon {
      display: block;
      z-index: 10;
    }
    .up-icon {
      cursor: pointer;
      display: none;
      position: absolute;
      width: 60px;
      height: 14px;
      top: 78px;
      left: 0;
      right: 0;
      margin: auto;
    }
    .header-left {
      display: flex;
      align-items: center;
      .vbw-logo {
        margin-right: 96px;
      }
      .menu {
        &-item {
          margin-right: 64px;
          font-weight: 400;
          font-size: 16px;
          color: #262626;
          display: flex;
          flex-direction: column;
          align-items: center;
          position: relative;
          cursor: pointer;
          &:hover {
            color: #2d68f6;
          }
          &:active {
            color: #0043e2;
          }
          .selected-line {
            position: absolute;
            top: 31px;
            width: 32px;
            height: 5px;
            background: #2d68f6;
            border-radius: 2px;
          }
        }
        &-active-item {
          font-weight: 500;
          color: #2d68f6;
        }
      }
    }

    .user-info {
      display: flex;
      align-items: center;
      position: relative;
      .user-guide {
        width: 32px;
        height: 32px;
        background: #0078db;
        border-radius: 8px;
        margin-right: 25px;
      }
      .avatar {
        width: 42px;
        height: 42px;
        border-radius: 50%;
        border: 1px solid #ffffff;
      }
      .info {
        display: flex;
        align-items: center;
        cursor: pointer;
        .name {
          margin: 0 4px 0 8px;
          font-family: PingFangSC-Medium, serif;
          font-weight: 500;
          font-size: 16px;
          color: #000000d9;
          cursor: pointer;
        }
      }
      ::v-deep .el-card {
        width: auto;
        min-width: 170px;
        height: auto;
        box-sizing: border-box;
        background: #ffffff;
        box-shadow: 0 1px 4px 0 #0000000f;
        border-radius: 2px;
        z-index: 999;
        position: absolute;
        top: 50px;
        right: 0;
        &__body {
          padding: 6px 8px !important;
        }
        .current-identity {
          width: 100%;
          padding: 6px 4px 8px;
          margin-bottom: 6px;
          border-bottom: 1px dashed #e4e7ed;
          line-height: 1.4;
          font-size: 13px;
          i.el-icon-office-building {
            color: #2d68f6;
            margin-right: 4px;
          }
          .identity-label {
            color: #8c8c8c;
            font-weight: 400;
          }
          .identity-text {
            display: inline-block;
            margin-top: 2px;
            color: #000000d9;
            font-weight: 500;
            font-size: 14px;
            word-break: break-all;
          }
        }
        .operate {
          width: 100%;
          min-width: 154px;
          height: 26px;
          line-height: 26px;
          border-radius: 2px;
          font-weight: 400;
          font-size: 14px;
          color: #000000d9;
          text-align: left;
          padding: 0 8px;
          box-sizing: border-box;
          cursor: pointer;
          i {
            font-size: 14px;
            color: #595959;
            margin-right: 6px;
          }
          &:hover,
          :active {
            background: #f6f7fe;
            i {
              color: #2d68f6;
            }
          }
        }
      }
    }
  }
  .screen-active-up {
    animation: slideUp 0.5s forwards;
  }
  .screen-header {
    position: absolute;
    left: 0;
    right: 0;
    width: 1265px;
    height: 78px;
    margin: auto;
    background: transparent url("~@/assets/images/layout/screen_background.png") no-repeat center top/cover;
    &:hover .down-icon {
      display: block;
      z-index: 10;
    }
    .down-icon {
      cursor: pointer;
      display: none;
      position: absolute;
      width: 60px;
      height: 14px;
      left: 0;
      right: 0;
      margin: auto;
    }
  }
  @keyframes slideUp {
    from {
      height: 0;
      top: 78px;
    }
    to {
      top: 0;
      height: 78px;
    }
  }
  @keyframes slideDown {
    from {
      top: -78px;
      height: 0;
    }
    to {
      top: 0;
      height: 78px;
    }
  }
}
</style>

<style lang="scss">
.admin-select-dialog {
  .el-dialog__body {
    padding: 20px 24px 8px;
  }
  .admin-select-list {
    max-height: 320px;
    overflow-y: auto;
  }
  .admin-select-item {
    position: relative;
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 14px 16px;
    margin-bottom: 10px;
    border: 1px solid #e4e7ed;
    border-radius: 4px;
    cursor: pointer;
    transition: all 0.2s;
    &:last-child {
      margin-bottom: 0;
    }
    &__main {
      flex: 1;
    }
    &__name {
      font-size: 14px;
      color: #000000d9;
      font-weight: 500;
    }
    &__role {
      font-size: 12px;
      color: #00000073;
      margin-top: 4px;
    }
    &.is-active {
      border-color: #2d68f6;
      background-color: #2d68f614;
      .admin-select-item__name {
        color: #2d68f6;
      }
      .admin-select-item__role {
        color: #2d68f6;
      }
      .el-icon-check {
        color: #2d68f6;
        font-weight: bold;
      }
    }
    .el-icon-check {
      font-size: 18px;
      color: #2d68f6;
      flex-shrink: 0;
    }
  }
}
</style>
