<template>
  <div class="shop-management">
    <vbw-box is-form>
      <el-form
        :model="searchForm"
        inline
      >
        <el-form-item label="搜索条件:">
          <el-input
            v-model="searchForm.keyword"
            placeholder="搜索门店名称"
            class="search-input"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item>
          <el-button @click="handleReset">重置</el-button>
          <el-button
            type="primary"
            @click="handleSearch"
          >
            查询
          </el-button>
        </el-form-item>
      </el-form>
    </vbw-box>
    <vbw-box is-margin>
      <div class="content-header">
        <vbw-title title="门店管理" />
        <el-button
          type="primary"
          @click="openAddDialog"
        >
          + 新建门店
        </el-button>
      </div>
      <div class="shop-list" v-if="shopList.length">
        <div
          v-for="shop in shopList"
          :key="shop.id"
          class="shop-card"
        >
          <div class="shop-info">
            <div class="shop-name">{{ shop.name }}</div>
            <div class="shop-address">{{ shop.region }}{{shop.region ? '·' : ''}}{{ shop.fullAddress }}</div>
          </div>
          <div class="shop-cameras">
            <template v-if="shop.devices && shop.devices.length">
              <el-tag
                v-for="camera in shop.devices"
                :key="camera.id"
                closable
                @close="handleRemoveCamera(shop, camera)"
              >
                {{ camera.equipmentName }}
              </el-tag>
            </template>
            <span v-else class="no-camera">未关联摄像头</span>
          </div>
          <div class="shop-actions">
            <el-button size="mini" @click="openEditDialog(shop)">编辑</el-button>
            <el-button
              type="primary"
              size="mini"
              @click="openBindCameraDialog(shop)"
            >
              +关联摄像头
            </el-button>
            <el-button
              type="danger"
              size="mini"
              @click="handleDelete(shop)"
            >
              删除
            </el-button>
          </div>
        </div>
      </div>
      <vbw-empty v-else />
      <vbw-pagination
        v-if="total > 0"
        :total="total"
        :page-size.sync="page.pageSize"
        :page-num.sync="page.pageNum"
        @change="loadShopData"
      />
    </vbw-box>

    <ShopDialog
      ref="shopDialogRef"
      @save="handleSaveShop"
    />
  </div>
</template>

<script>
import { debounce } from "@/utils/common";
import ShopDialog from "./components/ShopDialog";
import { getStoreList, saveStore, updateStore, updateStoreDevices, unbindDevice, deleteStore } from "@/api/user/shop-management";

export default {
  name: "ShopManagement",
  components: {
    ShopDialog,
  },
  data() {
    return {
      searchForm: {
        keyword: "",
      },
      page: {
        pageNum: 1,
        pageSize: 10,
      },
      shopList: [],
      total: 0,
      editingShopId: null,
    };
  },
  created() {
    this.handleSaveShop = debounce(this._handleSaveShop.bind(this), 500);
  },
  mounted() {
    this.handleSearch();
  },
  watch: {
    // 监听身份切换，重新请求数据
    "$store.state.user.selectedOwnerId"() {
      // 先清空旧企业数据，避免空数据时仍显示旧内容
      this.shopList = [];
      this.total = 0;
      this.page.pageNum = 1;
      this.handleSearch();
    },
  },
  methods: {
    loadShopData() {
      getStoreList({
        keyword: this.searchForm.keyword,
        pageNum: this.page.pageNum,
        pageSize: this.page.pageSize,
      })
        .then((res) => {
          if (res && (res.code === 0 || res.code === 200 || res.success)) {
            const data = res.data;
            if (data && data.records && Array.isArray(data.records)) {
              this.shopList = data.records.map((item) => ({
                id: item.id,
                name: item.name,
                province: item.province,
                city: item.city,
                district: item.district,
                address: item.address,
                fullAddress: item.fullAddress,
                region: item.region,
                enterpriseId: item.enterpriseId,
                createTime: item.createTime,
                devices: item.devices || [],
              }));
              this.total = data.total || 0;
            }
          }
        })
        .catch((error) => {
          console.error("加载门店数据失败:", error);
        });
    },
    handleSearch() {
      this.page.pageNum = 1;
      this.loadShopData();
    },
    handleReset() {
      this.page.pageNum = 1;
      this.searchForm = {
        keyword: "",
      };
      this.loadShopData();
    },
    openAddDialog() {
      this.$refs.shopDialogRef.open();
    },
    openEditDialog(shop) {
      this.editingShopId = shop.id;
      this.$refs.shopDialogRef.open(shop);
    },
    openBindCameraDialog(shop) {
      this.editingShopId = shop.id;
      this.$refs.shopDialogRef.open(shop, "bindCamera");
    },
    handleRemoveCamera(shop, camera) {
      this.$confirm(`确定解除该摄像头的关联吗？`, "提示", {
        confirmButtonText: "确定",
        cancelButtonText: "取消",
        type: "warning",
      })
        .then(() => {
          return unbindDevice(shop.id, camera.equipmentId);
        })
        .then((res) => {
          if (res.code === 0 || res.code === 200) {
            this.$message.success(`已移除摄像头「${camera.equipmentName}」`);
            this.handleSearch();
          } else {
            this.$message.error(res.message || "操作失败");
          }
        })
        .catch(() => {});
    },
    handleDelete(shop) {
      this.$confirm(`确定要删除门店「${shop.name}」吗？删除后该门店下的巡店记录将不再关联此门店`, "提示", {
        confirmButtonText: "确定",
        cancelButtonText: "取消",
        type: "warning",
      })
        .then(() => {
          return deleteStore(shop.id);
        })
        .then((res) => {
          if (res.code === 0 || res.code === 200) {
            this.$message.success("删除成功");
            this.handleSearch();
          } else {
            this.$message.error(res.message || "删除失败");
          }
        })
        .catch(() => {});
    },
    _handleSaveShop(data) {
      const requestData = { ...data };
      delete requestData.isEdit;
      delete requestData.isBindCameraMode;
      
      let apiFn;
      if (data.isBindCameraMode) {
        apiFn = updateStoreDevices(data.id, data.deviceIds);
      } else if (data.isEdit) {
        apiFn = updateStore({ ...requestData }, this.editingShopId);
      } else {
        apiFn = saveStore(requestData);
      }
      
      apiFn
        .then((res) => {
          console.log("res", res, res.code, "res.code");
          if (res.code==0 || res.code==200) {
            console.log("res200", data);
            this.$refs.shopDialogRef.close();
            if (data.isBindCameraMode) {
              this.$message.success("关联摄像头成功");
              this.handleSearch();
            } else if(data.isEdit) {
              this.$message.success("修改成功");
              this.handleSearch();
            } else {
              this.$message.success("新建成功");
              this.handleSearch();
            }
          } else {
            this.$message.error(res.message || "操作失败");
          }
        })
        .catch(() => {
          this.$message.error("操作失败");
        });
    },
  },
};
</script>

<style scoped lang="scss">
.shop-management {
  height: 100%;
  ::v-deep .vbw-box:first-child {
    .el-form {
      &-item:last-child {
        float: right;
      }
    }
  }
}

::v-deep .vbw-box:nth-child(2) {
    height: calc(100% - 100px);
    .content-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 24px;
    }
    .vbw-box-content {
      height: 100% !important;
      .vbw-pagination {
        margin-top: 10px;
      }
      .vbw-empty {
        height: calc(100% - 100px);
      }
    }
  }

.shop-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
  height: calc(100% - 100px);
  overflow: auto;
}

.shop-card {
  background: #ffffff;
  border: 1px solid #e7e9ea;
  border-radius: 8px;
  padding: 20px;
  transition: all 0.3s;

  &:hover {
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  }
}

.shop-info {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 12px;
}

.shop-name {
  font-size: 16px;
  font-weight: 600;
  color: #1f2329;
}

.shop-address {
  font-size: 14px;
  color: #303133
}

.shop-cameras {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 16px;
  padding-bottom: 16px;
  border-bottom: 1px solid #f0f0f0;
}

.no-camera {
  font-size: 13px;
  color: #8f959e;
}

.shop-actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}
</style>
