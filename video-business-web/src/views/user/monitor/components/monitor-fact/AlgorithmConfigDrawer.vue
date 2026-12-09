<!--
 - @description 视频监控-摄像头算法配置抽屉（仅开放算法启停）
-->
<template>
  <el-drawer
    :visible.sync="visible"
    direction="rtl"
    size="808px"
    :with-header="false"
    :append-to-body="true"
    custom-class="algorithm-config-drawer"
  >
    <div
      v-loading="loading"
      class="algorithm-config"
      element-loading-text="算法列表加载中"
    >
      <div class="algorithm-config__header">
        <div class="algorithm-config__title-wrap">
          <div class="algorithm-config__title">摄像头算法配置</div>
          <div class="algorithm-config__subtitle">
            当前设备：{{ deviceLabel }}
          </div>
        </div>
        <i
          class="el-icon-close algorithm-config__close"
          @click="onCancel"
        />
      </div>
      <div class="algorithm-config__body">
        <template v-if="groups.length">
          <div
            v-for="group in groups"
            :key="group.key"
            class="algorithm-group"
          >
            <div
              class="algorithm-group__header"
              @click="toggleGroup(group)"
            >
              <span class="algorithm-group__mark" />
              <span class="algorithm-group__title">{{ group.title }}</span>
              <i
                class="el-icon-arrow-down algorithm-group__arrow"
                :class="{ 'is-collapsed': group.collapsed }"
              />
            </div>
            <div class="algorithm-group__desc">共 {{ group.items.length }} 个算法</div>
            <div
              v-show="!group.collapsed"
              class="algorithm-group__list"
            >
              <div
                v-for="item in group.items"
                :key="item.algorithmId"
                class="algorithm-item"
                :class="{ 'is-disabled': !item.configured }"
              >
                <img
                  class="algorithm-item__icon"
                  :src="item.icon"
                  alt=""
                >
                <div class="algorithm-item__main">
                  <div class="algorithm-item__row">
                    <div class="algorithm-item__name">{{ item.name }}</div>
                    <el-switch
                      v-model="item.enabled"
                      class="algorithm-item__switch"
                      :width="46"
                      :disabled="item.switchDisabled || saving"
                      active-text="开"
                      inactive-text="关"
                      active-color="#2d68f6"
                      inactive-color="#e5e6eb"
                    />
                  </div>
                  <div class="algorithm-item__desc">{{ item.desc }}</div>
                </div>
              </div>
            </div>
          </div>
        </template>
        <div
          v-else-if="loadError"
          class="algorithm-config__empty"
        >
          <p>{{ loadError }}</p>
          <el-button
            type="text"
            @click="loadAlgorithms"
          >
            重新加载
          </el-button>
        </div>
        <div
          v-else-if="!loading"
          class="algorithm-config__empty"
        >
          当前设备未绑定 AI 资源包，或暂无可启停的算法
        </div>
        <div class="algorithm-config__tip">
          <p>本版只开放算法启停：检测区域、布防时段、间隔时间等参数沿用既有能力，不在本入口开放。</p>
          <p>华为相机侧算法由系统后台自动对接下发，无需在相机端操作。</p>
        </div>
      </div>
      <div class="algorithm-config__footer">
        <template v-if="readonly">
          <el-button
            size="medium"
            @click="onCancel"
          >
            关闭
          </el-button>
        </template>
        <template v-else>
          <el-button
            size="medium"
            :disabled="saving"
            @click="onCancel"
          >
            取消
          </el-button>
          <el-button
            type="primary"
            size="medium"
            :loading="saving"
            @click="onConfirm"
          >
            保存
          </el-button>
        </template>
      </div>
    </div>
  </el-drawer>
</template>

<script>
import { Drawer } from "element-ui";
import { getAllAiByDevice, changeAiConfigStatus } from "@/api/user/resource";

const ICONS = {
  timeout: require("@/assets/images/monitor/timeout.png"),
  cover: require("@/assets/images/monitor/cover.png"),
  remain: require("@/assets/images/monitor/remain.png"),
  mover: require("@/assets/images/monitor/mover.png"),
  hover: require("@/assets/images/monitor/hover.png"),
  clear: require("@/assets/images/monitor/clear.png"),
  default: require("@/assets/images/monitor/video_default.png"),
};

// 按算法编码映射图标，未知算法使用默认图标
const ICON_BY_CODE = {
  people_counting: ICONS.mover,
  person_gather: ICONS.timeout,
  invade: ICONS.remain,
  video_cover: ICONS.cover,
  cover: ICONS.cover,
  remain: ICONS.remain,
  move: ICONS.mover,
  hover: ICONS.hover,
  clean: ICONS.clear,
};

// 本期仅开放非客流算法启停
const PEOPLE_COUNTING_CODE = "people_counting";

export default {
  name: "AlgorithmConfigDrawer",
  components: {
    ElDrawer: Drawer,
  },
  data() {
    return {
      visible: false,
      loading: false,
      saving: false,
      loadError: "",
      readonly: false,
      device: {
        name: "",
        deviceId: "",
      },
      groups: [],
    };
  },
  computed: {
    deviceLabel() {
      const { name, deviceId } = this.device;
      if (!deviceId) return name || "-";
      return `${name || "-"} (${deviceId})`;
    },
    // 需要提交的启停变更
    changedItems() {
      const list = [];
      this.groups.forEach((group) => {
        group.items.forEach((item) => {
          if (!item.switchDisabled && item.enabled !== item.original) {
            list.push(item);
          }
        });
      });
      return list;
    },
  },
  methods: {
    /**
     * 打开抽屉
     * @param {Object} device 当前设备信息 name:设备名称 deviceId:设备主键ID readonly:是否只读
     */
    open(device = {}) {
      this.device = {
        name: device.name || "",
        deviceId: device.deviceId || "",
      };
      this.readonly = device.readonly === true;
      this.groups = [];
      this.loadError = "";
      this.visible = true;
      this.loadAlgorithms();
    },
    async loadAlgorithms() {
      if (!this.device.deviceId) {
        this.loadError = "缺少设备标识，无法加载算法列表";
        return;
      }
      this.loading = true;
      this.loadError = "";
      try {
        const res = await getAllAiByDevice({ equipmentId: this.device.deviceId });
        this.groups = this.buildGroups(res.data || []);
      } catch (err) {
        this.groups = [];
        this.loadError = "算法列表加载失败，请稍后重试";
      } finally {
        this.loading = false;
      }
    },
    buildGroups(list) {
      const groupMap = new Map();
      list.forEach((raw) => {
        const algorithmId = raw.algorithmId != null ? raw.algorithmId : raw.id;
        if (algorithmId == null) return;
        const configured = raw.configured === true;
        const original = raw.isStarted === true;
        const isPeopleCounting = raw.algorithmCode === PEOPLE_COUNTING_CODE;
        const sceneName = raw.resourceAlgorithmSceneName || "其他算法";
        if (!groupMap.has(sceneName)) {
          groupMap.set(sceneName, {
            key: sceneName,
            title: sceneName,
            collapsed: false,
            items: [],
          });
        }
        let desc = "已配置检测区域与布防时段";
        if (this.readonly) {
          desc = "当前账号仅可查看，暂不可修改";
        } else if (!configured) {
          desc = "未配置检测区域与布防时段，暂不可开启";
        } else if (isPeopleCounting) {
          desc = "客流算法暂不支持在此启停";
        }
        groupMap.get(sceneName).items.push({
          algorithmId,
          name: raw.algorithmName || "-",
          configured,
          enabled: original,
          original,
          icon: ICON_BY_CODE[raw.algorithmCode] || ICONS.default,
          desc,
          switchDisabled: this.readonly || !configured || isPeopleCounting,
        });
      });
      return Array.from(groupMap.values());
    },
    toggleGroup(group) {
      group.collapsed = !group.collapsed;
    },
    onCancel() {
      if (this.saving) return;
      this.visible = false;
    },
    async onConfirm() {
      if (this.saving || this.readonly) return;
      const changed = this.changedItems;
      if (!changed.length) {
        this.visible = false;
        return;
      }
      try {
        await this.$confirm(
          `本次将保存 ${changed.length} 个算法的启停状态，保存后立即下发到设备，是否继续？`,
          "保存确认",
          {
            type: "warning",
            confirmButtonText: "保存",
            cancelButtonText: "取消",
          }
        );
      } catch (err) {
        return;
      }
      this.saving = true;
      try {
        for (const item of changed) {
          await changeAiConfigStatus({
            equipmentId: this.device.deviceId,
            algorithmId: item.algorithmId,
            isStarted: item.enabled,
          });
          item.original = item.enabled;
        }
        this.$message.success("算法配置已保存");
        this.visible = false;
      } catch (err) {
        // 以设备当前状态为准回滚本地开关
        await this.loadAlgorithms();
        this.$message.error("保存失败，已恢复为设备当前状态");
      } finally {
        this.saving = false;
      }
    },
  },
};
</script>

<style lang="scss">
/* 抽屉通过 append-to-body 挂载到 body，需使用非 scoped 样式控制内部容器 */
.algorithm-config-drawer .el-drawer__body {
  padding: 0;
  overflow: hidden;
}
</style>

<style scoped lang="scss">
.algorithm-config {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: #ffffff;

  &__header {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    padding: 20px 24px 16px;
    border-bottom: 1px solid #e5e6eb;
  }

  &__title {
    font-weight: 600;
    font-size: 16px;
    line-height: 24px;
    color: #1d2129;
  }

  &__subtitle {
    margin-top: 4px;
    font-size: 13px;
    line-height: 20px;
    color: #86909c;
  }

  &__close {
    margin-top: 2px;
    font-size: 18px;
    color: #86909c;
    cursor: pointer;
    &:hover {
      color: #1d2129;
    }
  }

  &__body {
    flex: 1;
    padding: 20px 24px 8px;
    overflow-y: auto;
  }

  &__empty {
    padding: 48px 0;
    font-size: 14px;
    line-height: 22px;
    color: #86909c;
    text-align: center;

    p {
      margin: 0 0 4px;
    }
  }

  &__tip {
    margin-top: 8px;
    font-size: 13px;
    line-height: 22px;
    color: #86909c;
    p {
      margin: 0;
    }
  }

  &__footer {
    display: flex;
    justify-content: flex-end;
    gap: 12px;
    padding: 16px 24px;
    border-top: 1px solid #e5e6eb;
  }
}

.algorithm-group {
  margin-bottom: 20px;

  &__header {
    display: flex;
    align-items: center;
    cursor: pointer;
    user-select: none;
  }

  &__mark {
    flex-shrink: 0;
    width: 16px;
    height: 16px;
    margin-right: 8px;
    border-radius: 50%;
    background: #2d68f6;
  }

  &__title {
    font-weight: 600;
    font-size: 15px;
    line-height: 22px;
    color: #1d2129;
  }

  &__arrow {
    margin-left: 4px;
    font-size: 12px;
    color: #1d2129;
    transition: transform 0.2s;
    &.is-collapsed {
      transform: rotate(-90deg);
    }
  }

  &__desc {
    margin: 4px 0 12px 24px;
    font-size: 13px;
    line-height: 20px;
    color: #86909c;
  }

  &__list {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 16px;
  }
}

.algorithm-item {
  display: flex;
  align-items: center;
  min-height: 92px;
  padding: 16px;
  border: 1px solid #e5e6eb;
  border-radius: 8px;
  background: #ffffff;

  &.is-disabled {
    background: #f7f8fa;
  }

  &__icon {
    flex-shrink: 0;
    width: 48px;
    height: 48px;
    margin-right: 12px;
    object-fit: contain;
  }

  &__main {
    flex: 1;
    min-width: 0;
  }

  &__row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
  }

  &__name {
    font-weight: 500;
    font-size: 15px;
    line-height: 22px;
    color: #1d2129;
  }

  &__desc {
    margin-top: 4px;
    font-size: 12px;
    line-height: 18px;
    color: #86909c;
  }

  &__switch {
    flex-shrink: 0;
    height: 22px;
    line-height: 22px;

    ::v-deep .el-switch__core {
      height: 22px;
      border-radius: 11px;

      &::after {
        width: 18px;
        height: 18px;
      }
    }

    &.is-checked ::v-deep .el-switch__core::after {
      margin-left: -19px;
    }

    ::v-deep .el-switch__label {
      position: absolute;
      top: 0;
      z-index: 1;
      display: none;
      height: 22px;
      margin: 0;
      font-size: 12px;
      font-weight: 400;
      line-height: 22px;

      &.is-active {
        display: block;
      }

      span {
        font-size: 12px;
        line-height: 22px;
      }
    }

    ::v-deep .el-switch__label--left.is-active {
      right: 6px;
      color: #86909c;
    }

    ::v-deep .el-switch__label--right.is-active {
      left: 7px;
      color: #ffffff;
    }
  }
}
</style>
