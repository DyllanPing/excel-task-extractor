<!--
 * @Description: 管理端设备页 - 左侧组织树
-->
<template>
  <vbw-box class="device-tree">
    <div class="title">组织列表</div>
    <el-input
      suffix-icon="el-icon-search"
      placeholder="查询组织名称"
      v-model="orgName"
      clearable
      class="search-org"
    />
    <el-tree
      :data="treeList"
      :props="defaultProps"
      :filter-node-method="bindFilterNode"
      ref="tree"
      class="tree"
      @node-click="onHandleNodeClick"
      :expand-on-click-node="false"
      lazy
      :load="bindLoadData"
      node-key="id"
      :default-expanded-keys="defaultExpandedKeys"
      highlight-current
    />
  </vbw-box>
</template>

<script>
import { getRegionTree } from "@/api/admin/device"; 

export default {
  name: "AdminDeviceTree",
  data() {
    return {
      orgName: "",
      treeList: [],
      orgList: [],
      defaultProps: {
        children: "children",
        label: "name",
        isLeaf: "leaf",
      },
      defaultExpandedKeys: [],
    };
  },
  watch: {
    orgName(val) {
      this.$refs.tree.filter(val);
    },
  },
  methods: {
    async getRegionTreeList() {
      const res = await getRegionTree();
      if (res.code === 200) {
        this.orgList = Object.freeze(res.data[0].children);
        this.defaultExpandedKeys = [];
        this.getExpandedKeys(this.orgList);
      }
    },
    getExpandedKeys(dataList) {
      if (!dataList?.length) return;
      dataList.forEach((item) => {
        if (item.children?.length) {
          this.defaultExpandedKeys.push(item.id);
          this.getExpandedKeys(item.children);
        }
      });
    },
    bindFilterNode(val, data, node) {
      if (!val) return true;
      let parentNode = node.parent;
      let labels = [data.name];
      let level = 1;
      while (level < node.level) {
        labels = [...labels, parentNode.data.name];
        parentNode = parentNode.parent;
        level++;
      }
      return labels.some((label) => label.indexOf(val) !== -1);
    },
    onHandleNodeClick(data) {
      // 仅按组织筛选，不再加载/选择组织下账号
      this.$emit("node-click", { userId: "", regionId: data.id }, data);
    },
    async bindLoadData(node, resolve) {
      if (node.level === 0) {
        await this.getRegionTreeList();
        return resolve(this.orgList.map((item) => ({ ...item })));
      }
      if (node.level < 2) {
        const tmpList = this.getChildrenList(node.data.id);
        // 末级组织不再展开加载账号，标记为叶子节点
        return resolve(tmpList.map((item) => ({ ...item, leaf: true })));
      }
      return resolve([]);
    },
    getChildrenList(targetId) {
      let tmpList = null;
      function traverseFun(dataList) {
        if (!dataList?.length || tmpList) return;
        for (const element of dataList) {
          if (element.id === targetId) {
            tmpList = element.children || [];
            break;
          }
          traverseFun(element.children);
        }
      }
      traverseFun(this.orgList);
      return tmpList;
    },
  },
};
</script>

<style scoped lang="scss">
.device-tree {
  flex: 0 0 280px;
  width: 280px !important;
  height: 100%;
  margin-right: 0;
  ::v-deep .vbw-box-content {
    height: 100%;
    width: 100%;
  }
  .title {
    width: 100%;
    height: 24px;
    font-family: PingFangSC-Medium;
    font-weight: 500;
    font-size: 16px;
    color: #262626;
    letter-spacing: 0;
    line-height: 24px;
    margin: 8px 0 16px;
  }
  ::v-deep .el-input {
    width: 100% !important;
    &__inner {
      width: 100%;
      border-radius: 4px;
    }
  }
  .tree {
    margin-top: 16px;
    height: calc(100% - 96px);
    overflow: auto;
  }
}
</style>
