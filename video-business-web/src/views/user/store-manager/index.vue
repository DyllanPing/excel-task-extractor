<template>
  <div class="store-manager">
    <aside class="sm-sidebar">
      <nav class="sm-menu">
        <div
          class="sm-item sm-group"
          :class="{ closed: !reportOpen }"
          @click="reportOpen = !reportOpen"
        >
          <span class="sm-ic" v-html="ICON.report" />
          <span>经营报表</span>
          <span class="sm-arrow">›</span>
        </div>
        <div v-show="reportOpen" class="sm-leaves">
          <template v-for="item in reportMenus">
            <div
              :key="item.path"
              class="sm-item sm-leaf"
              :class="{ active: isActive(item.path) }"
              @click="go(item.path)"
            >
              {{ item.title }}
            </div>
            <div
              v-if="item.path === activePath && isOverview && outline.length > 1"
              :key="`${item.path}-outline`"
              class="sm-outline"
            >
              <div
                v-for="(label, index) in outline"
                :key="index"
                class="sm-ol-item"
                :class="{ on: outlineActive === index }"
                @click="onOutline(index)"
              >
                {{ label }}
              </div>
            </div>
          </template>
        </div>
        <div
          v-for="item in subMenus"
          :key="item.path"
          class="sm-item sm-sub"
          :class="{ active: isActive(item.path) }"
          @click="go(item.path)"
        >
          <span class="sm-ic" v-html="item.svg" />
          <span>{{ item.title }}</span>
        </div>
      </nav>
      <div class="sm-foot">V2.3.0</div>
    </aside>
    <div class="sm-content">
      <router-view :key="$route.path" />
    </div>
  </div>
</template>

<script>
const ICON = {
  report:
    '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><rect x="4" y="3" width="16" height="18" rx="2"/><path d="M8 16v-3"/><path d="M12 16V9"/><path d="M16 16v-6"/></svg>',
  inspection:
    '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><rect x="5" y="4" width="14" height="17" rx="2"/><path d="M9 4V3h6v1"/><path d="M9 12l2 2 4-4"/></svg>',
  stores:
    '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><path d="M3 9l1.8-4h14.4L21 9"/><path d="M4 9v11h16V9"/><path d="M9 20v-6h6v6"/></svg>',
  users:
    '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><circle cx="9" cy="8" r="3"/><path d="M3 20c0-3.3 2.7-6 6-6s6 2.7 6 6"/><path d="M16 5.5a3 3 0 0 1 0 5"/><path d="M17 14c2.3.6 4 2.7 4 5"/></svg>',
};

const REPORT_MENUS = [
  { path: "/user/store-manager/report/overview", title: "报表总览" },
  { path: "/user/store-manager/report/day", title: "日报表" },
  { path: "/user/store-manager/report/week", title: "周报表" },
  { path: "/user/store-manager/report/month", title: "月报表" },
  { path: "/user/store-manager/report/year", title: "年报表" },
  { path: "/user/store-manager/report/store-compare", title: "店铺对比" },
  { path: "/user/store-manager/report/area-compare", title: "区域对比" },
  { path: "/user/store-manager/report/holiday", title: "节假日报表" },
];

const SUB_MENUS = [
  {
    path: "/user/store-manager/Inspection-configuration",
    title: "点检配置",
    svg: ICON.inspection,
  },
  {
    path: "/user/store-manager/shop-management",
    title: "门店管理",
    svg: ICON.stores,
  },
  {
    path: "/user/store-manager/user-list",
    title: "用户列表",
    svg: ICON.users,
  },
];

export default {
  name: "StoreManager",
  data() {
    return {
      ICON,
      reportMenus: REPORT_MENUS,
      subMenus: SUB_MENUS,
      reportOpen: true,
      // 报表页内锚点目录
      outline: [],
      outlineActive: 0,
      olLock: false,
    };
  },
  computed: {
    // 当前路由
    activePath() {
      return this.$route.path;
    },
    // 是否处于报表总览
    isOverview() {
      return this.activePath === "/user/store-manager/report/overview";
    },
  },
  watch: {
    activePath() {
      this.outline = [];
      this.outlineActive = 0;
      this.$nextTick(this.rebuildOutline);
    },
  },
  mounted() {
    this.contentEl = this.$el.querySelector(".sm-content");
    if (this.contentEl) {
      this.contentEl.addEventListener("scroll", this.syncOutline, { passive: true });
      this.observer = new MutationObserver(this.scheduleRebuild);
      this.observer.observe(this.contentEl, { childList: true, subtree: true });
    }
    this.$nextTick(this.rebuildOutline);
  },
  beforeDestroy() {
    if (this.contentEl) {
      this.contentEl.removeEventListener("scroll", this.syncOutline);
    }
    if (this.observer) this.observer.disconnect();
    clearTimeout(this.rebuildTimer);
    clearTimeout(this.olLockTimer);
  },
  methods: {
    /**
     * 判断菜单是否选中
     * @param path 路径
     */
    isActive(path) {
      return this.activePath === path;
    },
    /**
     * 切换二级页面
     * @param path 路径
     */
    go(path) {
      if (this.activePath !== path) {
        this.$router.push(path);
      }
    },
    /**
     * 清理区块标题文案
     * @param title 标题节点
     */
    cleanLabel(title) {
      const clone = title.cloneNode(true);
      clone
        .querySelectorAll(
          ".title-note,.rp-title-note,.title-score,.live-badge,.tag,button,label"
        )
        .forEach((node) => node.remove());
      return (clone.textContent || "").replace(/\s+/g, " ").trim().slice(0, 14);
    },
    /**
     * 当前页面参与锚点的区块
     */
    outlineBoxes() {
      if (!this.contentEl || !this.isOverview) return [];
      const used = {};
      const boxes = [];
      Array.prototype.forEach.call(
        this.contentEl.querySelectorAll(".box, .rp-box"),
        (box) => {
          const title = box.querySelector(".box-title, .rp-box-title");
          if (!title) return;
          const label = this.cleanLabel(title);
          if (!label || used[label]) return;
          used[label] = 1;
          boxes.push({ el: box, label });
        }
      );
      return boxes;
    },
    /**
     * 重建页内锚点目录
     */
    rebuildOutline() {
      const boxes = this.outlineBoxes();
      const labels = boxes.length > 1 ? boxes.map((item) => item.label) : [];
      if (labels.join("|") === this.outline.join("|")) return;
      this.outline = labels;
      this.outlineActive = 0;
      this.$nextTick(this.syncOutline);
    },
    /**
     * DOM 变化后再重建（防抖）
     */
    scheduleRebuild() {
      clearTimeout(this.rebuildTimer);
      this.rebuildTimer = setTimeout(this.rebuildOutline, 120);
    },
    /**
     * 滚动时同步锚点高亮
     */
    syncOutline() {
      if (this.olLock || !this.contentEl || this.outline.length < 2) return;
      const boxes = this.outlineBoxes();
      if (!boxes.length) return;
      const cr = this.contentEl.getBoundingClientRect();
      let best = 0;
      boxes.forEach((item, index) => {
        const rel = item.el.getBoundingClientRect().top - cr.top;
        if (rel <= 80 && rel > -item.el.offsetHeight) best = index;
      });
      if (this.contentEl.scrollTop + this.contentEl.clientHeight >= this.contentEl.scrollHeight - 4) {
        best = boxes.length - 1;
      }
      this.outlineActive = best;
    },
    /**
     * 点击锚点滚动到对应区块
     * @param index 序号
     */
    onOutline(index) {
      const boxes = this.outlineBoxes();
      const target = boxes[index];
      if (!target) return;
      this.outlineActive = index;
      this.olLock = true;
      clearTimeout(this.olLockTimer);
      this.olLockTimer = setTimeout(() => {
        this.olLock = false;
      }, 700);
      target.el.scrollIntoView({ behavior: "smooth", block: "start" });
    },
  },
};
</script>

<style scoped lang="scss">
.store-manager {
  position: fixed;
  top: 78px;
  right: 0;
  bottom: 0;
  left: 0;
  display: flex;
  align-items: stretch;
  gap: 24px;
  padding: 24px;
  overflow: hidden;

  .sm-sidebar {
    flex: 0 0 240px;
    width: 240px;
    display: flex;
    flex-direction: column;
    background: #ffffff;
    border-radius: 8px;
    box-shadow: 0 1px 3px 0 #3d71e81a;
    overflow: hidden;
    z-index: 5;
  }

  .sm-menu {
    flex: 1;
    overflow-y: auto;
    padding: 12px 12px 20px;
  }

  .sm-item {
    position: relative;
    display: flex;
    align-items: center;
    gap: 9px;
    height: 36px;
    padding: 0 10px;
    border-radius: 8px;
    font-size: 14px;
    color: #3a3f47;
    cursor: pointer;
    user-select: none;
    transition: background 0.12s, color 0.12s;

    &:hover {
      background: #f5f8ff;
      color: #2d68f6;
    }

    &.active {
      background: #edf2ff;
      color: #2d68f6;
      font-weight: 500;
    }
  }

  .sm-ic {
    flex: 0 0 16px;
    width: 16px;
    height: 16px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: #8c8c8c;

    ::v-deep svg {
      width: 16px;
      height: 16px;
    }
  }

  .sm-item:hover .sm-ic {
    color: #2d68f6;
  }

  .sm-group {
    font-weight: 500;
    color: #262626;
  }

  .sm-arrow {
    margin-left: auto;
    font-size: 13px;
    line-height: 1;
    color: #bfbfbf;
    transform: rotate(90deg);
    transition: transform 0.15s;
  }

  .sm-group.closed .sm-arrow {
    transform: rotate(0);
  }

  .sm-leaf {
    height: 33px;
    padding-left: 34px;
    font-size: 14px;
    color: #595959;

    &::before {
      content: "";
      position: absolute;
      top: 50%;
      left: 18px;
      width: 4.5px;
      height: 4.5px;
      border-radius: 50%;
      background: #d9d9d9;
      transform: translateY(-50%);
      transition: all 0.15s;
    }

    &:hover::before {
      background: #2d68f6;
    }

    &.active {
      color: #2d68f6;
      font-weight: 500;
      background: #edf2ff;
    }

    &.active::before {
      background: #2d68f6;
      box-shadow: 0 0 0 3px rgba(45, 104, 246, 0.14);
    }
  }

  .sm-sub {
    height: 36px;
  }

  .sm-outline {
    margin: 1px 0 8px;
    padding: 2px 0;
  }

  .sm-ol-item {
    position: relative;
    display: flex;
    align-items: center;
    height: 29px;
    padding: 0 10px 0 38px;
    border-radius: 6px;
    font-size: 13px;
    color: #8c8c8c;
    cursor: pointer;
    transition: background 0.12s, color 0.12s;

    &::before {
      content: "";
      position: absolute;
      top: 50%;
      left: 21px;
      width: 3px;
      height: 3px;
      border-radius: 50%;
      background: #d9d9d9;
      transform: translateY(-50%);
      transition: all 0.15s;
    }

    &:hover {
      background: #f5f8ff;
      color: #2d68f6;

      &::before {
        background: #2d68f6;
      }
    }

    &.on {
      color: #2d68f6;
      font-weight: 500;

      &::before {
        width: 5px;
        height: 5px;
        background: #2d68f6;
      }
    }
  }

  .sm-foot {
    padding: 12px 20px;
    border-top: 1px solid #f0f1f5;
    font-size: 12px;
    color: #bfbfbf;
  }

  .sm-content {
    flex: 1;
    min-width: 0;
    height: 100%;
    overflow-y: auto;
    background: #ffffff;
    border-radius: 8px;
    box-shadow: 0 1px 3px 0 #3d71e81a;
    padding: 24px;
    /* 滚动条默认隐藏，悬停滚动区域时淡入 */
    scrollbar-width: thin;
    scrollbar-color: transparent transparent;
    &::-webkit-scrollbar {
      width: 6px;
      height: 6px;
    }
    &::-webkit-scrollbar-track {
      background: transparent;
    }
    &::-webkit-scrollbar-thumb {
      background: transparent;
      border-radius: 3px;
    }
    &:hover {
      scrollbar-color: rgba(31, 35, 41, 0.18) transparent;
      &::-webkit-scrollbar-thumb {
        background: rgba(31, 35, 41, 0.14);
      }
    }
  }
}
</style>

<style lang="scss">
@import "../report/report.scss";
</style>
