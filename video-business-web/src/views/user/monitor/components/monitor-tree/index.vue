<template>
  <!--设备树-->
  <div class="monitor-tree">
    <el-tree
      ref="tree"
      :data="deviceTree"
      :props="defaultProps"
      node-key="id"
      :highlight-current="false"
      :expand-on-click-node="false"
      @node-click="onNodeClick"
    >
      <template #default="{ node, data }">
        <div
          class="monitor-tree-item"
          draggable="true"
          @dragstart="onDragStart($event, node)"
          @dragend="onDragEnd"
        >
          <img
            :src="getCameraIcon(data)"
            alt="摄像头"
            class="icon"
            v-if="data.type === 'device'"
          />
          <el-tooltip
            effect="dark"
            :content="data.name"
            placement="top"
          >
            <span class="label">{{ data.name }}</span>
          </el-tooltip>
          <span v-if="data.type === 'group'">({{ data.deviceCount }})</span>
        </div>
      </template>
    </el-tree>
  </div>
</template>

<script>
import ICON_CAMERA_ONLINE from "@/assets/images/monitor/icon_camera_online.png";
import ICON_CAMERA_OFFLINE from "@/assets/images/monitor/icon_camera_offline.png";
export default {
  name: "index",
  props: {
    // 设备树
    deviceTree: {
      type: Array,
      default: () => [],
    },
  },
  data() {
    return {
      // 默认配置
      defaultProps: {
        children: "children",
        label: "name",
      },
    };
  },
  methods: {
    /**
     * 获取设备图标
     * @param device 设备
     */
    getCameraIcon(device) {
      if (this.$store.getters.dict.onlineStatus[device.online] === "在线") {
        return ICON_CAMERA_ONLINE;
      }
      return ICON_CAMERA_OFFLINE;
    },
    /**
     * 开始拖拽
     * @param e 事件
     * @param node 节点
     */
    onDragStart(e, node) {
      e.dataTransfer.effectAllowed = node.data.type === "group" ? "none" : "all";
      e.dataTransfer.setData("text", JSON.stringify(node.data));
    },
    /**
     * 结束拖拽
     * @param e 事件
     */
    onDragEnd(e) {
      e.dataTransfer.clearData("text");
    },
    /**
     * 设备树节点点击事件
     * @param data 节点数据
     */
    onNodeClick(data) {
      this.$emit("node-click", data);
    },
  },
};
</script>

<style scoped lang="scss">
.monitor-tree {
  flex: 1;
  width: 100%;
  min-height: 0;
  height: 100%;
  ::v-deep .el-tree {
    width: 100%;
    height: 100%;
    overflow-x: hidden;
    overflow-y: auto;
    &-node {
      &.is-current > .el-tree-node__content {
        background: #0052d90f;
        color: #0052d9;
      }
      &__content {
        height: 40px;
        font-size: 14px;
        color: #0e192ad9;
        .icon {
          width: 14px;
          height: 14px;
          margin-right: 8px;
        }
        &:hover {
          background: #0052d90f;
        }
      }
    }
  }
  &-item {
    display: flex;
    overflow: hidden;
    align-items: center;
    .label {
      flex: 1;
      overflow: hidden;
      white-space: nowrap;
      text-overflow: ellipsis;
    }
  }
}
</style>
