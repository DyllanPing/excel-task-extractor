<!--
 * @Author: yangyanjun
 * @Date: 2024-08-13 11:33:14
 * @LastEditors: Please set LastEditors
 * @LastEditTime: 2024-09-12 14:57:34
 * @FilePath: \video-business-web\src\views\admin\device\index.vue
 * @Description: 视频设备
-->
<template>
  <div class="device">
    <!-- 左边的区域树 -->
    <vbw-box class="left">
      <!-- 标题 -->
      <div class="title">组织列表</div>
      <!-- 搜索框 -->
      <el-input
        suffix-icon="el-icon-search"
        placeholder="查询组织名称"
        v-model="orgName"
        clearable
        class="search-org"
      />
      <!-- 树结构 -->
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
    <!-- 右侧树结构 -->
    <div class="right">
      <!-- 搜索栏 -->

      <vbw-box class="search-header">
        <!-- 搜索框 -->
        <div class="search-header-form">
          <!-- 设备编号 -->
          <div class="form-item">
            <div class="label">设备编号：</div>
            <el-input
              v-model="formBinding.deviceId"
              clearable
              maxlength="25"
              placeholder="请输入设备编号"
            />
          </div>
          <!-- 用户账号 -->
          <div class="form-item">
            <div class="label username-label">用户账号：</div>
            <el-input
              clearable
              v-model="formBinding.username"
              maxlength="11"
              placeholder="请输入用户账号"
            />
          </div>
          <!-- 设备状态 -->
          <div class="form-item">
            <div class="label">设备状态：</div>
            <el-select
              v-model="formBinding.online"
              placeholder="请选择设备状态"
              clearable
            >
              <el-option
                v-for="(value, key) in dict.onlineStatus"
                :key="key"
                :label="value"
                :value="key"
              />
            </el-select>
          </div>
          <!-- 产品类型 -->
          <div class="form-item">
            <div class="label">产品类型：</div>
            <el-select
              v-model="formBinding.resourceTypeIds"
              class="product-type-select"
              placeholder="请选择产品类型"
              multiple
              collapse-tags
              clearable
            >
              <el-option
                v-for="item in productTypeOptions"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
          </div>
          <!-- 资源包信息 -->
          <div class="form-item">
            <div class="label long-label">资源包信息：</div>
            <el-input
              v-model="formBinding.resource"
              clearable
              maxlength="25"
              placeholder="请输入资源包信息"
              :disabled="productTypeSelected"
            />
          </div>
          <!-- 宽带 -->
          <div class="form-item">
            <div class="label long-label" style="width: 120px;">宽带账号/接入号：</div>
            <el-input
              v-model="formBinding.serialNumber"
              clearable
              maxlength="25"
              placeholder="请输入宽带"
            />
          </div>
          <!-- 通道编号 -->
          <div class="form-item">
            <div class="label">通道编号：</div>
            <el-input
              v-model="formBinding.channelId"
              clearable
              maxlength="50"
              placeholder="请输入通道编号"
            />
          </div>
          <!-- MAC 地址 -->
          <div class="form-item">
            <div class="label long-label">MAC地址：</div>
            <el-input
              v-model="formBinding.macAddress"
              clearable
              maxlength="50"
              placeholder="请输入MAC地址"
            />
          </div>
        </div>
        <!-- 搜索按钮 -->
        <div class="search-header-btn">
          <el-button
            type="default"
            @click="onReset"
          >
            重 置
          </el-button>
          <el-button
            type="primary"
            @click="onSearch"
          >
            查 询
          </el-button>
          <el-button
            type="default"
            :loading="exportLoading"
            @click="onExport"
          >
            导 出
          </el-button>
        </div>
      </vbw-box>
      <!-- 内容部分 -->
        <vbw-box
        isMargin
        class="content"
      >
        <!-- 标题 -->
        <vbw-title title="视频设备" />
        <div
          class="has-data"
          v-if="tableData.length"
        >
          <el-table
            :data="tableData"
            style="width: 100%"
            height="calc(100% - 72px)"
            v-loading="loading"
          >
            <!-- 序号 -->
            <el-table-column
              type="index"
              align="center"
              label="序号"
              :index="bindCurrentIndex"
              width="80"
            />
            <!-- 设备编号 -->
            <el-table-column
              prop="deviceId"
              label="设备编号"
              show-overflow-tooltip
              min-width="200"
            />
            <!-- 企业名称 -->
            <el-table-column
              prop="enterpriseName"
              label="企业名称"
              show-overflow-tooltip
              min-width="200"
            />
            <!-- 设备名称 -->
            <el-table-column
              prop="name"
              label="设备名称"
              show-overflow-tooltip
              min-width="200"
            />
            <!-- 设备组织 -->
            <el-table-column
              prop="deviceDept"
              label="设备组织"
              show-overflow-tooltip
              min-width="200"
            />
            <!-- 用户账号 -->
            <el-table-column
              prop="username"
              label="用户账号"
              label-class-name="label-username"
              show-overflow-tooltip
              min-width="200"
            >
              <template #header>
                用户账号
                <img
                  :src="isDesensitized ? IMAGE_HIDE : IMAGE_SHOW"
                  @click="onDesensitized"
                  alt="eyes"
                  class="icon-eyes"
                />
              </template>
              <template #default="scope">
                {{
                  isDesensitized
                    ? formatPhoneNumber(scope.row.username)
                    : scope.row.username
                }}
              </template>
            </el-table-column>
            <!-- 状态 -->
            <el-table-column
              prop="online"
              label="状态"
              min-width="160"
            >
              <template #default="scope">
                <vbw-tag :text="dict.onlineStatus[scope.row.online]" />
              </template>
            </el-table-column>
            <!-- 资源包信息 -->
            <el-table-column
              prop="resource"
              label="资源包信息"
              min-width="200"
              show-overflow-tooltip
            />
            <!-- 宽带 -->
            <el-table-column
              prop="serialNumber"
              label="宽带账号/接入号"
              min-width="200"
              show-overflow-tooltip
            />
            <!-- 通道编号 -->
            <el-table-column
              prop="channelId"
              label="通道编号"
              min-width="160"
              show-overflow-tooltip
            />
            <!-- MAC 地址 -->
            <el-table-column
              prop="macAddress"
              label="MAC地址"
              min-width="180"
              show-overflow-tooltip
            />
            <!-- 资源包信息 -->
            
            <el-table-column
              label="推送状态"
              min-width="160"
              align="center"
            >
              <template  #default="scope">
                <div class="push-btn-container" @click="handlerPushBtnClick(scope.row, $event)">
                  <div class="push-btn" data-target="meituan" :class="scope.row.meituanPushStatus == '1' ? 'meituan-push' : ''">美</div>
                  <div class="push-btn" data-target="shijianju" :class="scope.row.mclzPushStatus == '1' ? 'shi-jian-ju-push' : ''">市</div>
                  <div class="push-btn" data-target="taobao" :class="scope.row.taobaoPushStatus == '1' ? 'taobao-push' : ''">淘</div>
                </div>
              </template>
            </el-table-column>

            <!-- 创建时间 -->
            <el-table-column
              prop="createTime"
              label="创建时间"
              min-width="200"
              show-overflow-tooltip
            />
            <el-table-column
              label="操作"
              min-width="360"
              fixed="right"
              align="center"
            >
              <template #default="scope">
                <div class="device-push-actions" @click="handlerPushActionClick(scope.row, $event)">
                  <el-button
                    type="text"
                    size="small"
                    class="device-push-action-btn"
                    data-target="meituan"
                  >
                    {{ pushActionLabel(scope.row, 'meituan') }}
                  </el-button>
                  <el-button
                    type="text"
                    size="small"
                    class="device-push-action-btn"
                    data-target="market"
                  >
                    {{ pushActionLabel(scope.row, 'market') }}
                  </el-button>
                  <el-button
                    type="text"
                    size="small"
                    class="device-push-action-btn"
                    data-target="taobao"
                  >
                    {{ pushActionLabel(scope.row, 'taobao') }}
                  </el-button>
                  <el-button
                    type="text"
                    size="small"
                    class="device-audio-action-btn"
                    :loading="isAudioSwitching(scope.row)"
                    @click.stop="onToggleAudio(scope.row)"
                  >
                    {{ audioActionLabel(scope.row) }}
                  </el-button>
                </div>
              </template>
            </el-table-column>

          </el-table>
          <!-- 分页 -->
          <div class="paging">
            <vbw-pagination
              :total="total"
              :page-num.sync="page.pageNum"
              :page-size.sync="page.pageSize"
              @change="onPageChange"
            />
          </div>
        </div>
        <vbw-empty v-else />
      </vbw-box>
    </div>

    <push-meituan ref="PushMeituan" @meituanBind="getDeviceList" @meituanUnbind="getDeviceList" />
    <push-taobao ref="PushTaobao" @taobaoBind="getDeviceList" @taobaoUnbind="getDeviceList" />
    <push-market ref="PushMarket"  @marketBind="getDeviceList" @marketUnbind="getDeviceList" />
  </div>
</template>

<script>
import {
  getUserByRegionId,
  getRegionTree,
  getDeviceListAPI,
  exportDevice,
  updateAudio,
} from "@/api/admin/device";
import { getResourceInfoDict } from "@/api/admin/resource";
import { maskPhone, deepClone, formatTime } from "@/utils/common";
import { aes } from "@/utils/cryption";
import { mapGetters } from "vuex";
import PushMeituan from "./components/comp-push-meituan/index.vue";
import PushMarket from "./components/comp-push-market/index.vue";
import PushTaobao from "./components/comp-push-taobao/index.vue";
// import MonitorTaobao from "./MonitorTaobao.vue";

export default {
  name: "AdminDevice",
  components: {
    PushMeituan,
    PushMarket,
    PushTaobao,
  },
  data() {
    return {
      // 搜索组织名称
      orgName: "",
      // 展示在树上的列表
      treeList: [],
      // 组织列表
      orgList: [],
      // 树映射关系
      defaultProps: {
        children: "children",
        label: "name",
        isLeaf: "leaf",
      },
      // 区域或用户id
      regionUserIds: {
        // 区域id
        regionId: "",
        // 用户id
        userId: "",
      },
      // 表单绑定数据
      formBinding: deepClone(this.initForm),
      // 查询搜索参数
      searchForm: {},
      // 分页数据
      page: deepClone(this.initPage),
      // 表格数据列表
      tableData: [],
      // 数据总数
      total: 0,
      // 默认展开节点
      defaultExpandedKeys: [],
      // 是否脱敏
      isDesensitized: true,
      // 显示小眼睛图标
      IMAGE_SHOW: require("@/assets/images/admin/device/icon_show.png"),
      // 隐藏小眼睛图标
      IMAGE_HIDE: require("@/assets/images/admin/device/icon_hide.png"),
      // 加载中
      loading: false,
      // 导出中
      exportLoading: false,
      // 正在切换音频的设备，格式为 deviceId_channelId
      audioSwitchingKey: "",
      // 产品类型选项，来自资源包字典
      productTypeOptions: [],
    };
  },
  watch: {
    orgName(val) {
      this.$refs.tree.filter(val);
    },
  },
  computed: {
    ...mapGetters(["dict"]),
    // 已选产品类型时，资源包信息不可输入
    productTypeSelected() {
      return (
        Array.isArray(this.formBinding.resourceTypeIds) &&
        this.formBinding.resourceTypeIds.length > 0
      );
    },
  },
  beforeCreate() {
    this.initPage = {
      // 当前页
      pageNum: 1,
      // 当前页数量
      pageSize: 10,
    };
    this.initForm = {
      // 设备编号
      deviceId: "",
      // 用户账号
      username: "",
      // 设备状态
      online: "",
      // 产品类型，多选
      resourceTypeIds: [],
      // 资源包信息
      resource: "",
      // 宽带账号/接入号
      serialNumber: "",
      // 通道编号（模糊匹配）
      channelId: "",
      // MAC 地址（模糊匹配）
      macAddress: "",
    };
  },
  created() {
    this.loadProductTypes();
    this.getDeviceList();
  },
  methods: {
    /**
     * @description: 获取设备列表
     * @return {*}
     */
    getDeviceList() {
      this.loading = true;
      const data = {
        ...this.regionUserIds,
        ...this.searchForm,
        ...this.page,
      };
      getDeviceListAPI(data)
        .then((res) => {
          this.total = res.data.total;
          this.tableData = res.data.records;
          this.tableData.forEach((item) => {
            item.username = aes.de(item.username);
          });
        })
        .finally(() => {
          this.loading = false;
        });
    },
    /**
     * @description: 加载产品类型选项
     * @return {*}
     */
    loadProductTypes() {
      getResourceInfoDict().then((res) => {
        const raw = res.data && res.data.productTypes;
        const list = Array.isArray(raw) ? raw : [];
        this.productTypeOptions = list
          .map((item) => {
            if (!item || typeof item !== "object") return null;
            const value =
              item.id != null && item.id !== "" ? item.id : item.value;
            if (value == null || value === "") return null;
            return {
              value,
              label: item.name || item.label || String(value),
            };
          })
          .filter((item) => item);
      });
    },
    /**
     * @description: 组装已生效的查询条件。已选产品类型时 resource 传空字符串，输入框文本仍保留
     * @return {*}
     */
    buildSearchForm() {
      const resourceTypeIds = Array.isArray(this.formBinding.resourceTypeIds)
        ? this.formBinding.resourceTypeIds.slice()
        : [];
      return {
        ...this.formBinding,
        resourceTypeIds,
        resource: resourceTypeIds.length ? "" : this.formBinding.resource,
        username:
          this.formBinding.username && aes.en(this.formBinding.username),
      };
    },
    /**
     * @description: 搜索按钮
     * @return {*}
     */
    onSearch() {
      this.page.pageNum = 1;
      this.searchForm = this.buildSearchForm();
      this.getDeviceList();
    },

    /**
     * @description: 重置按钮
     * @return {*}
     */
    onReset() {
      this.formBinding = deepClone(this.initForm);

      this.searchForm = deepClone(this.initForm);
      this.page = deepClone(this.initPage);
      this.getDeviceList();
    },

    /**
     * 按当前组织/用户与搜索条件导出设备列表（与列表查询条件一致，不受分页影响）
     */
    onExport() {
      const params = {
        ...this.regionUserIds,
        ...this.searchForm,
      };
      this.exportLoading = true;
      exportDevice(params)
        .then((blob) => {
          if (!(blob instanceof Blob)) {
            this.$message.error("导出失败，请稍后重试");
            return;
          }
          const fileName = `视频设备_${formatTime(new Date(), "yyyyMMdd_HHmmss")}.xlsx`;
          const a = document.createElement("a");
          a.style.display = "none";
          a.href = URL.createObjectURL(blob);
          a.download = fileName;
          document.body.appendChild(a);
          a.click();
          URL.revokeObjectURL(a.href);
          document.body.removeChild(a);
          this.$message.success("导出成功");
        })
        .catch(() => {
          this.$message.error("导出失败，请稍后重试");
        })
        .finally(() => {
          this.exportLoading = false;
        });
    },

    /**
     * @description: 获取地区树列表
     * @return {*}
     */
    async getRegionTreeList() {
      const res = await getRegionTree();
      if (res.code === 200) {
        this.orgList = Object.freeze(res.data[0].children);

        this.defaultExpandedKeys = [];
        this.getExpandedKeys(this.orgList);
      }
    },

    /**
     * @description: 获取默认展开的节点
     * @param {*} dataList 遍历数组
     * @param {*} keys  默认展开的节点
     * @return {*}
     */
    getExpandedKeys(dataList) {
      if (!dataList?.length) return;
      dataList.forEach((item) => {
        if (item.children?.length) {
          this.defaultExpandedKeys.push(item.id);
          this.getExpandedKeys(item.children);
        }
      });
    },

    /**
     * @description: 区域树过滤函数
     * @param {*} val 搜索值
     * @param {*} data 当前节点数据
     * @param {*} node 当前节点对象
     * @return {*}
     */
    bindFilterNode(val, data, node) {
      if (!val) return true;
      let parentNode = node.parent;
      // 保存所有要检查的label
      let labels = [data.name];
      let level = 1;
      // 找到所有的父节点并将对应的label保存到labels中
      while (level < node.level) {
        labels = [...labels, parentNode.data.name];
        parentNode = parentNode.parent;
        level++;
      }
      // 本身和父节点的label中有val，都判断为筛选成功
      return labels.some((label) => label.indexOf(val) !== -1);
    },

    /**
     * @description: 树节点点击事件
     * @param {*} data 点击的节点数据
     * @return {*}
     */
    onHandleNodeClick(data) {
      // 点击的节点为区域，则传regionId，同时userId清空
      // 点击的节点为用户，同理
      if (data.leaf) {
        this.regionUserIds.regionId = "";
        this.regionUserIds.userId = data.id;
      } else {
        this.regionUserIds.userId = "";
        this.regionUserIds.regionId = data.id;
      }
      this.page.pageNum = 1;
      this.getDeviceList();
    },
    /**
     * @description: 懒加载绑定函数
     * @param {*} node 当前节点
     * @param {*} resolve 回调函数，用于返回加载的数据，以构建树结构
     * @return {*}
     */
    async bindLoadData(node, resolve) {
      // 初始化根节点数据
      if (node.level === 0) {
        await this.getRegionTreeList();
        return resolve(
          this.orgList.map((item) => {
            return {
              ...item,
            };
          })
        );
      }
      // 加载中间层级节点数据
      else if (node.level < 2) {
        const tmpList = this.getChildrenList(node.data.id);
        return resolve(
          tmpList.map((item) => {
            return {
              ...item,
            };
          })
        );
      }
      // 处理最深层级节点
      else if (node.level === 2) {
        const params = {
          regionId: node.data.id,
        };
        let tmpList = [];
        const res = await getUserByRegionId(params);
        if (res.code === 200) {
          tmpList = res.data;
        }
        return resolve(
          tmpList.map((item) => {
            return {
              ...item,
            };
          })
        );
      }
      return resolve([]);
    },
    /**
     * @description: 获取对应id下的子节点
     * @param {*} targetId 对应的id
     * @return {*}
     */
    getChildrenList(targetId) {
      let tmpList = null;
      function traverseFun(dataList) {
        // 数组不存在或已找到目标节点，结束递归
        if (!dataList?.length || tmpList) {
          return;
        }
        for (const element of dataList) {
          if (element.id === targetId) {
            tmpList = element.children || [];
            // 获取到数据跳出循环
            break;
          } else traverseFun(element.children);
        }
      }
      traverseFun(this.orgList);
      return tmpList;
    },
    /**
     * @description: 获取当前序号
     * @param {*} index 当前table默认序号
     * @return {*}
     */
    bindCurrentIndex(index) {
      return index + this.page.pageSize * (this.page.pageNum - 1) + 1;
    },
    /**
     * @description: 分页器变化
     * @return {*}
     */
    onPageChange() {
      this.getDeviceList();
    },
    /**
     * @description: 用户号隐藏
     * @param {*} phone 手机号
     * @return {*}
     */
    formatPhoneNumber(phone) {
      return maskPhone(phone);
    },
    /**
     * @description: 点击脱敏图标
     * @return {*}
     */
    onDesensitized() {
      this.isDesensitized = !this.isDesensitized;
    },

    

    /**
     * 推送状态按钮：事件委托到父容器，通过 data-target 识别渠道
     */
    handlerPushBtnClick(row, event) {
      const btn = event.target.closest(".push-btn");
      if (!btn) return;
      const channel = this.resolvePushChannel(btn.dataset.target);
      if (channel) {
        this.onDevicePush(row, channel);
      }
    },

    /**
     * 操作列按钮：事件委托到父容器，通过 data-target 识别渠道
     */
    handlerPushActionClick(row, event) {
      const btn = event.target.closest(".device-push-action-btn");
      if (!btn) return;
      const channel = this.resolvePushChannel(btn.dataset.target);
      if (channel) {
        this.onDevicePush(row, channel);
      }
    },

    resolvePushChannel(target) {
      const targetMap = {
        meituan: "meituan",
        shijianju: "market",
        taobao: "taobao",
      };
      return targetMap[target] || target;
    },

    pushActionLabel(row, channel) {
      if (channel === "meituan") {
        return row.meituanPushStatus  == 1 ? "解绑美团" : "上美团";
      }
      if (channel === "market") {
        return "推送市监局";
      }
      if (channel === "taobao") {
        return row.taobaoPushStatus == 1 ? "解绑淘宝" : "上淘宝闪购";
      }
      return "";
    },
    
    audioActionLabel(row) {
      return row && row.audioEnabled === true ? "关闭音频" : "打开音频";
    },

    audioRowKey(row) {
      return `${row.deviceId || ""}_${row.channelId || ""}`;
    },

    isAudioSwitching(row) {
      return this.audioSwitchingKey === this.audioRowKey(row);
    },

    /**
     * 按当前音频状态打开或关闭，提交前二次确认
     */
    onToggleAudio(row) {
      if (this.isAudioSwitching(row)) return;
      if (!row.deviceId || !row.channelId) {
        this.$message.warning("缺少设备编号或通道编号，无法设置音频");
        return;
      }
      const isOpen = row.audioEnabled !== true;
      const actionText = isOpen ? "打开" : "关闭";
      const deviceName = row.name || row.deviceId;
      this.$confirm(`确定${actionText}设备「${deviceName}」的音频吗？`, "提示", {
        type: "warning",
      })
        .then(() => {
          this.submitAudioSwitch(row, isOpen);
        })
        .catch(() => {});
    },

    submitAudioSwitch(row, isOpen) {
      this.audioSwitchingKey = this.audioRowKey(row);
      updateAudio({
        deviceId: [row.deviceId],
        channelId: [row.channelId],
        isOpen,
      })
        .then((res) => {
          this.$set(row, "audioEnabled", isOpen);
          const tip = typeof res.data === "string" && res.data ? res.data : "设置成功";
          this.$message.success(tip);
        })
        .finally(() => {
          if (this.audioSwitchingKey === this.audioRowKey(row)) {
            this.audioSwitchingKey = "";
          }
        });
    },

    onDevicePush(row, channel) {
      if((channel === "meituan")){
        this.$refs.PushMeituan.open(row);
      }
      if((channel === "taobao")){
        this.$refs.PushTaobao.open(row);
      }
      if((channel === "market")){
        if(!row.pushMclz){
          this.$message.warning("该设备不支持推送市监局");
          return
        }
        const marketMode = row.mclzPushStatus == 1 ? "detail" : "push";
        this.$refs.PushMarket.open(row, marketMode);
      }
    },
  },
};
</script>

<style scoped lang="scss">
.device {
  width: 100%;
  height: 100%;
  display: flex;
  justify-content: flex-start;
  align-items: center;
  .left {
    width: 318px;
    height: 100%;
    margin-right: 16px;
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
      width: 286px !important;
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
  .right {
    width: calc(100% - 334px);
    height: 100%;
    .search-header {
      width: 100%;
      height: 168px;
      ::v-deep .vbw-box-content {
        height: 100%;
        width: 100%;
        display: flex;
        justify-content: flex-start;
        align-items: center;
      }
      .search-header-form {
        flex: 80%;
        display: flex;
        justify-content: flex-start;
        align-items: center;
        flex-wrap: wrap;
        gap: 12px 16px;
        .form-item {
          display: flex;
          justify-content: flex-start;
          align-items: center;
          .label {
            width: 70px;
            height: 22px;
            line-height: 22px;
            font-weight: 400;
            font-size: 14px;
            color: #262626;
          }
          .long-label {
            width: 84px;
          }
          .username-label {
            width: 110px;
          }
          .product-type-select {
            ::v-deep .el-select__tags {
              flex-wrap: nowrap;
            }
            ::v-deep .el-input__inner {
              height: 32px !important;
            }
          }
        }
      }
      .search-header-btn {
        flex: 15%;
        display: flex;
        justify-content: flex-end;
        align-items: center;
      }
    }
    .content {
      height: calc(100% - 184px);
      ::v-deep .vbw-box-content {
        height: 100%;
        width: 100%;
        padding-bottom: 8px !important;
      }
      .vbw-title {
        height: 16px;
      }

      .has-data {
        width: 100%;
        height: calc(100% - 32px);
        margin-top: 16px;
        .paging {
          width: 100%;
          height: 56px;
          margin-top: 16px;
          padding: 12px 0;
        }
        ::v-deep .el-table {
          th,
          td {
            height: 54px;
          }
          .label-username {
            display: flex;
            justify-content: flex-start;
            align-items: center;
            .icon-eyes {
              cursor: pointer;
              height: 16px;
              width: 16px;
              margin-left: 8px;
            }
          }
        }
      }
      .vbw-empty {
        height: calc(100% - 24px);
      }
    }
  }
  .push-btn-container {
    display: flex;
    gap: 8px;
    justify-content: center;
    align-items: center;
    .push-btn {
      width: 20px;
      height: 20px;
      border-radius: 4px;
      color: #fff;
      background-color: #ddd;
      text-align: center;
      line-height: 20px;
      font-size: 12px;
      cursor: pointer;
    }
    .meituan-push {
      background-color: #e6a23c;
    }
    .shi-jian-ju-push {
      background-color: #0052d9;
    }
    .taobao-push {
      background-color: #fc8848;
    }
    .jing-dong-push {
      background-color: #f56c6c;
    }
  }

  .device-push-actions {
    display: flex;
    flex-wrap: wrap;
    justify-content: center;
    align-items: center;
    gap: 4px 8px;
    background-color: #fff;
  }
  .device-push-action-btn,
  .device-audio-action-btn {
    padding: 0 4px;
    margin: 0;
  }

}
</style>
