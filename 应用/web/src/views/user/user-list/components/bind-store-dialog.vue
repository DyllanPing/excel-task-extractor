<template>
  <vbw-dialog
    :title="dialogTitle"
    :visible="dialogVisible"
    width="500px"
    append-to-body
    cancel-text="取消"
    confirm-text="确认保存"
    @cancel="onClose"
    @confirm="onSave"
  >
    <div class="bind-store-dialog">
      <div class="user-info">
        <div class="info-label">当前用户</div>
        <div class="info-value">{{ currentUser?.name || currentUser?.username }} ({{ currentUser?.userId }})</div>
      </div>

      <div class="store-select">
        <div class="select-label">绑定门店*</div>
        <el-table
          :data="storeList"
          :show-header="false"
          class="store-table"
          max-height="300px"
        >
          <el-table-column width="50" align="center">
            <template slot-scope="scope">
              <el-checkbox
                :checked="selectedStoreIds.includes(scope.row.id)"
                @change="(val) => onStoreChange(val, scope.row.id)"
              />
            </template>
          </el-table-column>
          <el-table-column
            prop="name"
            label="门店名称"
          >
            <template slot-scope="scope">
              {{ scope.row.name }}
            </template>
          </el-table-column>
        </el-table>
      </div>
    </div>
  </vbw-dialog>
</template>

<script>
export default {
  name: "BindStoreDialog",
  data() {
    return {
      dialogVisible: false,
      editingData: null,
      storeList: [],
      selectedStoreIds: [],
    };
  },
  computed: {
    dialogTitle() {
      return "门店绑定";
    },
    currentUser() {
      return this.editingData;
    },
  },
  methods: {
    open(data = null) {
      this.editingData = data;
      this.storeList = [
        { id: "1", name: "长沙果多美" },
        { id: "2", name: "长沙果多美" },
        { id: "3", name: "成都果多美" },
        { id: "4", name: "苏州吴中果多美" },
        { id: "5", name: "苏州吴中果中果多美" },
        { id: "6", name: "杭州果多美" },
        { id: "7", name: "合肥果多美" },
      ];
      if (data && data.store) {
        const storeNames = data.store.split("、");
        this.selectedStoreIds = this.storeList
          .filter((store) => storeNames.includes(store.name))
          .map((store) => store.id);
      } else {
        this.selectedStoreIds = [];
      }
      this.dialogVisible = true;
    },
    close() {
      this.onClose();
    },
    onClose() {
      this.dialogVisible = false;
      this.editingData = null;
      this.storeList = [];
      this.selectedStoreIds = [];
      this.$emit("close");
    },
    onStoreChange(val, storeId) {
      if (val) {
        this.selectedStoreIds.push(storeId);
      } else {
        this.selectedStoreIds = this.selectedStoreIds.filter((id) => id !== storeId);
      }
    },
    onSave() {
      const selectedStores = this.storeList.filter((store) =>
        this.selectedStoreIds.includes(store.id)
      );
      this.$emit("save", {
        userId: this.editingData?.userId,
        storeIds: this.selectedStoreIds,
        stores: selectedStores.map((s) => s.name),
      });
    },
  },
};
</script>

<style scoped lang="scss">
.bind-store-dialog {
  .user-info {
    padding: 16px;
    background: #f8f9fa;
    border-radius: 8px;
    margin-bottom: 20px;
  }

  .info-label {
    font-size: 13px;
    color: #8f959e;
    margin-bottom: 4px;
  }

  .info-value {
    font-size: 14px;
    color: #1f2329;
    font-weight: 500;
  }

  .mt-16 {
    margin-top: 16px;
  }

  .store-select {
    margin-top: 16px;
  }

  .select-label {
    display: inline-block;
    width: 85px;
    text-align: right;
    margin-right: 12px;
    color: #646a73;
    font-size: 14px;
  }

  .store-table {
    border: 1px solid #e7e9ea;
    border-radius: 8px;
    margin-top: 8px;
  }
}
</style>