<template>
  <vbw-dialog
    title="详情"
    :visible="visible"
    :append-to-body="true"
    :modal-append-to-body="true"
    @cancel="visible = false"
    @confirm="onConfirm"
    width="900px"
  >
    <el-form
      :model="form"
      inline
    >
      <el-form-item label="设备名称:">
        <el-input v-model="form.deviceName" placeholder="模糊查询"/>
      </el-form-item>
      <!-- <el-form-item label="通道编号">
        <el-input v-model="form.channelId" />
      </el-form-item> -->
      <!-- 重置、搜索 -->
      <el-form-item>
        <el-button @click="onReset">重 置</el-button>
        <el-button
          @click="onSearch"
          type="primary"
        >
          查 询
        </el-button>
      </el-form-item>
    </el-form>
    <div class="bindClass">
      <vbw-title :title="`资源包余量（${ resourceRemain }/${ resourceTotal }）`" />
      <el-button @click="onOpenBind" type="primary" v-if="activeTab === '1'" :disabled="!resourceRemain">绑定设备</el-button>
    </div>
    <el-table
      v-loading="isTableLoading"
      :data="deviceList"
      v-if="deviceList.length > 0"
      height="300px"
    >
      <el-table-column
        prop="deviceName"
        label="设备名称"
        show-overflow-tooltip
      />
      <el-table-column
        prop="deviceId"
        label="设备编号"
        width="200"
      />
      <el-table-column
        prop="channelId"
        label="通道编号"
        width="200"
      />
      <!-- <el-table-column
        prop="deviceDept"
        label="组织"
        show-overflow-tooltip
      /> -->
      <el-table-column
        prop="bindTime"
        label="绑定时间"
        width="200"
        v-if="activeTab === '1'"
      >
      <template #default="scope">
        {{   scope.row.bindTime.replace("T", " ") }}
      </template>
      </el-table-column>
      <el-table-column
        prop="resourceUseCount"
        label="资源包使用量"
        width="120"
        v-if="activeTab === '2'"
      />
      <el-table-column
        prop="pushTime"
        label="推送时间"
        width="200"
        v-if="activeTab === '3'"
      />
              <!-- 绑定设备 -->
      <el-table-column
        prop="pushType"
        label="推送类型"
        min-width="80"
        v-if="activeTab === '3'"
      >
        <template #default="scoped">
          <!-- 1-市监局，2-美团，3-淘宝闪购，4-京东 -->
          <span v-if="scoped.row.pushType == 1">市监局</span>
          <span v-if="scoped.row.pushType == 2">美团</span>
          <span v-if="scoped.row.pushType == 3">淘宝闪购</span>
          <span v-if="scoped.row.pushType == 4">京东</span>
        </template>
      </el-table-column>
      <!-- 操作 -->
      <el-table-column
        label="操作"
        :width="activeTab !== '2' ? 100 : 200"
      >
        <template #default="scope">
          <!-- <el-button
            type="text"
            @click="onOperate(scope.row)"
            :disabled="!propInfo.remainPeriod"
          >
            配置
          </el-button> -->
          <el-popconfirm
            type="danger"
            :title="`确定要解绑设备${scope.row.deviceName}吗？ 解绑后，该设备关联的 AI 算法配置将自动关闭；若已对接市监局，相关数据推送也将中止。`"
            @confirm="onUnBind(scope.row)"
            v-if="activeTab === '1'"
          >
            <template #reference>
              <el-button
                link
                type="primary"
              >
                解绑
              </el-button>
            </template>
          </el-popconfirm>
          <el-button
            type="primary"
            plain
            @click="onOperate(scope.row)"
            v-if="activeTab === '2'"
            :disabled="!resourceRemain"
          >
            AI配置
          </el-button>
          <el-popconfirm
            type="danger"
            title="请确认是否删除该配置?"
            @confirm="onDeleteConf(scope.row)"
            v-if="activeTab === '2'"
          >
            <template #reference>
              <el-button
                link
                type="primary"
                class="delete-config-btn"
              >
                删除配置
              </el-button>
            </template>
          </el-popconfirm>

          <el-button
            link
            v-if="activeTab === '3' && scope.row.pushType != 0"
            type="primary"
            @click="onUnPush(scope.row)"
          >
            {{ scope.row.pushType == 1 ? "更改推送" : "取消推送" }}
          </el-button>

        </template>
      </el-table-column>
    </el-table>
    <!-- 空数据的盒子 -->
    <vbw-empty
      v-loading="isTableLoading"
      v-else
    />
    <vbw-pagination
      v-if="total > 0"
      :total="total"
      :page-size.sync="page.pageSize"
      :page-num.sync="page.pageNum"
      @change="onPaginationChange"
    />
    <!-- 绑定设备弹窗 -->
    <DeviceBind
      ref="deviceBind"
      @bind-success="onBindSuccess"
    />

    <push-meituan ref="PushMeituan" @meituanBind="getList" @meituanUnbind="getList" />
    <push-taobao ref="PushTaobao" @taobaoBind="getList" @taobaoUnbind="getList" />
    <push-market ref="PushMarket"  @marketBind="getList" @marketUnbind="getList" />

  </vbw-dialog>
  
</template>

<script>
import { deepClone } from "@/utils/common";
import { getResourceDeviceList, unbindDevices, removeAiDeviceConfig } from "@/api/user/resource";
import DeviceBind from "../device-bind";
import PushMeituan from "@/views/admin/device/components/comp-push-meituan/index.vue";
import PushMarket from "@/views/admin/device/components/comp-push-market/index.vue";
import PushTaobao from "@/views/admin/device/components/comp-push-taobao/index.vue";

export default {
  name: "DeviceList",
  components: {
    DeviceBind,
    PushMeituan,
    PushMarket,
    PushTaobao
  },
  data() {
    return {
      // 弹窗是否显示
      visible: false,
      // 资源包id
      resourceId: "",
      // 表单
      form: {
        deviceName: "",
        channelId: "",
      },
      // 搜索表单
      searchForm: {},
      // 设备列表
      deviceList: [],
      // 表格加载
      isTableLoading: false,
      // 分页
      page: {
        pageNum: 1,
        pageSize: 10,
      },
      // 总条数
      total: 0,
      // 信息
      propInfo: {},
      // tab
      activeTab: '1',
      // 资源包总量
      resourceTotal: 0,
      // 可用资源包数量
      resourceRemain: 0
    };
  },
  methods: {
    /**
     * 列表
     */
    getList() {
      const params = {
        resourceId: this.resourceId,
        ...this.searchForm,
        ...this.page,
      };
      this.isTableLoading = true;
      getResourceDeviceList(params)
        .then((res) => {
          this.deviceList = res.data.records;
          this.deviceList.forEach(item => {
            if (item.pushTime) {
              const date = new Date(item.pushTime);
              if (!isNaN(date.getTime())) {
                // 使用中国区域，并指定日期时间组件为2位数字，24小时制
                item.pushTime = date.toLocaleString('zh-CN', {
                  year: 'numeric',
                  month: '2-digit',
                  day: '2-digit',
                  hour: '2-digit',
                  minute: '2-digit',
                  second: '2-digit',
                  hour12: false
                }).replace(/\//g, '-');
              } else {
                item.pushTime = '';
              }
            } else {
              item.pushTime = '';
            }
          });
          this.total = res.data.total;
          this.resourceTotal = res.data.totalCount
          this.resourceRemain = res.data.totalCount - res.data.usedCount
        })
        .finally(() => {
          this.isTableLoading = false;
        });
    },
    /**
     * 打开弹窗，供外部调用
     * @param {Object} row 该行数据
     */
    open(row, activeTab) {
      this.resourceId = row.id;
      this.propInfo = row;
      this.visible = true;
      this.activeTab = activeTab
      this.getList();
    },

    /**
     * 确定按钮
     */
    onConfirm() {
      this.visible = false;
    },
    /**
     * 重置按钮
     */
    onReset() {
      const $data = this.$options.data();
      this.form = deepClone($data.form);
      this.onSearch();
    },
    // 打开绑定设备弹窗
    onOpenBind() {
      if (!this.resourceId) return;
      this.$refs.deviceBind && this.$refs.deviceBind.open({ id: this.resourceId });
    },
    /**
     * 绑定设备成功：刷新当前设备列表并通知父级刷新资源包列表
     */
    onBindSuccess() {
      this.getList();
      this.$emit("resource-change");
    },
    /**
     * 查询按钮
     */
    onSearch() {
      this.page.pageNum = 1;
      this.searchForm = deepClone(this.form);
      this.getList();
    },
    /**
     * 操作按钮
     */
    onOperate(row) {
      this.$emit("config", {
        ...this.propInfo,
        ...row,
        resourceId: this.resourceId,
      });
    },
    /**
     * 分页
     */
    onPaginationChange() {
      this.getList();
    },
    // 解绑
    onUnBind(row) {
      this.isTableLoading = true;
      unbindDevices({ resourceId: this.resourceId, equipmentIds: [row.equipmentId] })
        .then(() => {
          this.getList();
          this.$emit("resource-change");
        })
        .finally(() => {
          this.isTableLoading = false;
        });
    },
    // 删除配置
    onDeleteConf(row) {
      this.isTableLoading = true;
      const data = {
        resourceId: this.resourceId,
        equipmentId: row.equipmentId,
      };
      removeAiDeviceConfig(data)
        .then(() => {
          this.getList();
          this.$emit("resource-change");
        })
        .finally(() => {
          this.isTableLoading = false;
        });
    },
    // 取消推送
    onUnPush(row) {
      if(row.pushType == 1){
        const marketMode =  "detail" ;
        this.$refs.PushMarket.open({
          id:row.equipmentId,
          name:row.deviceName,
        }, marketMode);
        return;
      }
      if(row.pushType == 2){
        this.$refs.PushMeituan.open({
          id:row.equipmentId,
          name:row.deviceName,
        });
        return;
      }
      if(row.pushType == 3){
        this.$refs.PushTaobao.open({
          id:row.equipmentId,
          name:row.deviceName,
        });
        return;
      }
    }
  },
};
</script>

<style scoped lang="scss">
.el-form {
  &-item:last-child {
    float: right;
  }
}
.el-table {
  margin: 16px 0;
}

.delete-config-btn {
  margin-left: 16px;
}

.bindClass{
  display: flex;
  flex-direction: row;
  justify-content: space-between;
  width: 100%;
  padding-right: 10px;
}
</style>
