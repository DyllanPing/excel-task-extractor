<template>
  <vbw-dialog
    :title="dialogTitle"
    :visible="dialogVisible"
    width="735px"
    append-to-body
    cancel-text="取消"
    confirm-text="确定"
    @cancel="onClose"
    @confirm="onSave"
  >
    <el-form
      :model="form"
      :rules="currentRules"
      label-width="85px"
      ref="formRef"
    >
      <template v-if="!isBindCameraMode">
        <el-form-item
          label="门店名称"
          prop="name"
        >
          <el-input
            v-model="form.name"
            placeholder="请输入门店名称"
            class="full-width-input"
            :maxlength="20"
            show-word-limit
          />
        </el-form-item>

        <el-row :gutter="16">
          <el-col :span="8">
            <el-form-item 
              prop="province" 
              label="省份"
            >
              <el-select
                v-model="form.province"
                placeholder="请选择省份"
                @change="onProvinceChange"
                class="area-select"
              >
                <el-option
                  v-for="item in provinces"
                  :key="item.value"
                  :label="item.label"
                  :value="item.label"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item prop="city" label="城市">
              <el-select
                v-model="form.city"
                placeholder="请选择城市"
                @change="onCityChange"
                class="area-select"
              >
                <el-option
                  v-for="item in cities"
                  :key="item.value"
                  :label="item.label"
                  :value="item.label"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item prop="district" label="区/县">
              <el-select
                v-model="form.district"
                placeholder="请选择区/县"
                class="area-select"
              >
                <el-option
                  v-for="item in districts"
                  :key="item.value"
                  :label="item.label"
                  :value="item.label"
                />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item
          label="详细地址"
          prop="address"
        >
          <el-input
            v-model="form.address"
            placeholder="请输入详细地址"
            class="full-width-input"
            :maxlength="50"
            show-word-limit
          />
        </el-form-item>

        <el-form-item
          label="所属区域"
          prop="region"
        >
          <el-select
            v-model="form.region"
            placeholder="请选择所属区域"
            class="full-width-select"
          >
            <el-option label="华东区" value="华东区" />
            <el-option label="华中区" value="华中区" />
            <el-option label="华南区" value="华南区" />
            <el-option label="西南区" value="西南区" />
            <el-option label="西北区" value="西北区" />
            <el-option label="华北区" value="华北区" />
            <el-option label="东北区" value="东北区" />
          </el-select>
        </el-form-item>
      </template>

      <el-form-item label="关联摄像头" v-if="isBindCameraMode || dialogTitle === '新建门店'">
        <el-table
          :data="cameras"
          :show-header="false"
          size="small"
          class="camera-table"
        >
          <el-table-column width="50" align="center">
            <template slot-scope="scope">
              <el-checkbox
                :checked="form.cameraIds.includes(scope.row.id)"
                :disabled="scope.row.occupied && !form.cameraIds.includes(scope.row.id)"
                @change="(val) => onCameraChange(val, scope.row.id)"
              />
            </template>
          </el-table-column>
            <el-table-column 
            prop="name" label="设备名称" width="100">
              <template slot-scope="scope">
                {{ scope.row.name }}
              </template>
            </el-table-column>
            <el-table-column width="80" align="center">
              <template slot-scope="scope">
                <el-tag
                  v-if="scope.row.status === 'online'"
                  type="success"
                  size="mini"
                >
                  在线
                </el-tag>
                <el-tag
                  v-else
                  type="danger"
                  size="mini"
                >
                  离线
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column width="120" align="center">
              <template slot-scope="scope">
                <el-tag
                  v-if="scope.row.occupied"
                  type="warning"
                  size="mini"
                >
                 {{ scope.row.occupied ? '已被' + scope.row.occupiedStoreName + '占用' : '' }}
                </el-tag>
              </template>
            </el-table-column>
          </el-table>
      </el-form-item>
    </el-form>
  </vbw-dialog>
</template>

<script>
import { deepClone } from "@/utils/common";
import VbwDialog from "@/components/vbw-dialog";
import { getAreaList } from "@/api/user/shop-management/area";
import { getAvailableDevices } from "@/api/user/shop-management/camera";
import { getStoreDetail } from "@/api/user/shop-management";

export default {
  name: "ShopDialog",
  components: {
    VbwDialog,
  },
  data() {
    return {
      dialogVisible: false,
      form: {},
      editingData: null,
      isBindCameraMode: false,
      cameras: [],
      originData: [],
      provinces: [],
      cities: [],
      districts: [],
      rules: {
        name: [{ required: true, message: "请输入门店名称", trigger: "blur" }],
        province: [
          { required: true, message: "请选择省份", trigger: "change" },
        ],
        city: [{ required: true, message: "请选择城市", trigger: "change" }],
        district: [
          { required: true, message: "请选择区/县", trigger: "change" },
        ],
        address: [
          { required: true, message: "请输入详细地址", trigger: "blur" },
        ],
      },
    };
  },
  computed: {
    dialogTitle() {
      if (this.isBindCameraMode) {
        return `${this.editingData?.name}门店关联摄像头`;
      }
      return this.editingData ? "编辑门店" : "新建门店";
    },
    currentRules() {
      if (this.isBindCameraMode) {
        return {};
      }
      return this.rules;
    },
  },
  methods: {
    loadAvailableDevices() {
      getAvailableDevices()
        .then((res) => {
          if ((res.code === 0 || res.code === 200) && res.data && res.data.length) {
            this.cameras = res.data.map((item) => ({
              id: item.equipmentId,
              name: item.equipmentName,
              status: item.online === 1 ? "online" : "offline",
              occupied: item.occupied,
              occupiedStoreName: item.occupiedStoreName,
            }));
          } 
        })
        .catch(() => {
        });
    },
  
    onCameraChange(val, cameraId) {
      const index = this.form.cameraIds.indexOf(cameraId);
      if (val && index === -1) {
        this.form.cameraIds.push(cameraId);
      } else if (!val && index !== -1) {
        this.form.cameraIds.splice(index, 1);
      }
    },
    loadAreaData() {
      return getAreaList()
        .then((res) => {
          if ((res.code === 0 || res.code === 200) && res.data && res.data.length) {
            this.originData = res.data;
            this.provinces = this.originData.map((item) => ({
              label: item.name,
              value: item.id,
            }));
          }
        })
        .catch(() => {});
    },
    updateAreaData() {
      if (this.form.province) {
        const provinceIndex = this.originData.findIndex((p) => p.id === this.form.province);
        if (provinceIndex !== -1) {
          this.cities = this.originData[provinceIndex].children.map((item) => ({
            label: item.name,
            value: item.id,
          }));
        }
      }
      if (this.form.city) {
        const provinceIndex = this.originData.findIndex((p) => p.id === this.form.province);
        if (provinceIndex !== -1) {
          const cityIndex = this.originData[provinceIndex].children.findIndex(
            (c) => c.id === this.form.city
          );
          if (cityIndex !== -1) {
            this.districts = this.originData[provinceIndex].children[cityIndex].children.map(
              (item) => ({
                label: item.name,
                value: item.id,
              })
            );
          }
        }
      }
    },
    open(data = null, mode = "normal") {
      this.editingData = data;
      this.isBindCameraMode = mode === "bindCamera";
      const loadAreaPromise = this.isBindCameraMode 
        ? Promise.resolve() 
        : (this.originData.length ? Promise.resolve() : this.loadAreaData());
      
      if (data) {
        const promises = [loadAreaPromise, getStoreDetail(data.id)];
        if (this.isBindCameraMode) {
          promises.push(this.loadAvailableDevicesPromise());
        }
        
        Promise.all(promises)
          .then((results) => {
            const storeDetailRes = this.isBindCameraMode ? results[1] : results[1];
            
            if ((storeDetailRes.code === 0 || storeDetailRes.code === 200) && storeDetailRes.data) {
              const detail = storeDetailRes.data;
              this.form = {
                id: detail.id,
                name: detail.name,
                province: detail.province,
                city: detail.city,
                district: detail.district,
                address: detail.address || "",
                region: detail.region,
                cameraIds: (detail.devices || []).map((d) => d.equipmentId),
              };
              
              if (this.isBindCameraMode && this.cameras.length > 0) {
                const currentDeviceIds = new Set((detail.devices || []).map((d) => d.equipmentId));
                this.cameras = this.cameras.map((cam) => ({
                  ...cam,
                  occupied: currentDeviceIds.has(cam.id) ? false : cam.occupied,
                }));
              } else if (!this.isBindCameraMode) {
                this.cameras = (detail.devices || []).map((d) => ({
                  id: d.equipmentId,
                  name: d.equipmentName,
                  status: d.online === 1 ? "online" : "offline",
                  occupied: d.occupied,
                  occupiedStoreName: d.occupiedStoreName,
                }));
              }
            } else {
              this.form = deepClone({
                id: data.id,
                name: data.name,
                province: data.province,
                city: data.city,
                district: data.district,
                address: data.address || "",
                region: data.region,
                cameraIds: [],
              });
              if (this.isBindCameraMode) {
                this.loadAvailableDevices();
              }
            }
            this.$nextTick(() => {
              if (!this.isBindCameraMode) {
                const originalCity = this.form.city;
                const originalDistrict = this.form.district;
                this.onProvinceChange(this.form.province);
                if (originalCity) {
                  this.onCityChange(originalCity);
                  this.form.district = originalDistrict;
                }
              }
              this.$refs.formRef?.clearValidate();
            });
          })
          .catch(() => {
            this.form = deepClone({
              id: data.id,
              name: data.name,
              province: data.province,
              city: data.city,
              district: data.district,
              address: data.address || "",
              region: data.region,
              cameraIds: [],
            });
            if (this.isBindCameraMode) {
              this.loadAvailableDevices();
            }
            this.$nextTick(() => {
              if (!this.isBindCameraMode) {
                const originalCity = this.form.city;
                const originalDistrict = this.form.district;
                this.onProvinceChange(this.form.province);
                if (originalCity) {
                  this.onCityChange(originalCity);
                  this.form.district = originalDistrict;
                }
              }
              this.$refs.formRef?.clearValidate();
            });
          })
          .finally(() => {
            this.dialogVisible = true;
          });
      } else {
        loadAreaPromise.then(() => {
          this.form = {
            name: "",
            province: "",
            city: "",
            district: "",
            address: "",
            region: "",
            cameraIds: [],
          };
          this.cities = [];
          this.districts = [];
          this.loadAvailableDevices();
          this.dialogVisible = true;
          this.$nextTick(() => {
            this.$refs.formRef?.clearValidate();
          });
        });
      }
    },
    loadAvailableDevicesPromise() {
      return getAvailableDevices()
        .then((res) => {
          if ((res.code === 0 || res.code === 200) && res.data && res.data.length) {
            this.cameras = res.data.map((item) => ({
              id: item.equipmentId,
              name: item.equipmentName,
              status: item.online === 1 ? "online" : "offline",
              occupied: item.occupied,
              occupiedStoreName: item.occupiedStoreName,
            }));
          }
        })
        .catch(() => {});
    },
    onProvinceChange(province) {
      if (province) {
        const provinceIndex = this.originData.findIndex((p) => p.name === province);
        if (provinceIndex !== -1) {
          this.cities = this.originData[provinceIndex].children.map((item) => ({
            label: item.name,
            value: item.name,
          }));
          this.form.district = "";
          this.districts = [];
        }
      } else {
        this.cities = [];
        this.districts = [];
        this.form.city = "";
        this.form.district = "";
      }
    },
    onCityChange(city) {
      if (city && this.form.province) {
        const provinceIndex = this.originData.findIndex((p) => p.name === this.form.province);
        if (provinceIndex !== -1) {
          const cityIndex = this.originData[provinceIndex].children.findIndex(
            (c) => c.name === city
          );
          if (cityIndex !== -1) {
            this.districts = this.originData[provinceIndex].children[cityIndex].children.map(
              (item) => ({
                label: item.name,
                value: item.name,
              })
            );
            this.form.district = "";
          }
        }
      } else {
        this.districts = [];
        this.form.district = "";
      }
    },
    onClose() {
      this.dialogVisible = false;
      this.editingData = null;
      this.isBindCameraMode = false;
      this.form = {};
      this.cities = [];
      this.districts = [];
      this.cameras = [];
      this.$refs.formRef?.clearValidate();
      this.$emit("close");
    },
    close() {
      this.onClose();
    },
    onSave() {
      this.$refs.formRef.validate((valid) => {
        if (valid) {
          const result = {
            id: this.form.id,
            address: this.form.address,
            city: this.form.city,
            deviceIds: this.form.cameraIds || [],
            district: this.form.district,
            name: this.form.name,
            province: this.form.province,
            region: this.form.region,
            isEdit: !!this.editingData,
            isBindCameraMode: this.isBindCameraMode,
          };
          this.$emit("save", result);
        }
      });
    },
  },
};
</script>

<style scoped lang="scss">
::v-deep .el-dialog__body {
  overflow: auto !important;
  .el-table__body{
    width: 100% !important;
  }
}
.full-width-input,
.full-width-select {
  width: 100%;
  ::v-deep .el-input__inner {
    width: 100% !important;
  }
  ::v-deep .el-input--small {
    width: 100% !important;
  }
}
.area-select {
  ::v-deep .el-input--small {
    width: 100% !important;
  }
  ::v-deep .el-input__inner {
    width: 100% !important;
  }
}
.camera-item {
  display: flex;
  align-items: center;
  padding: 12px;
  border-bottom: 1px solid #f0f0f0;

  &:last-child {
    border-bottom: none;
  }
}

.camera-name {
  flex: 1;
  margin-left: 12px;
}

.camera-status {
  width: 50px;
  flex-shrink: 0;
}

.camera-tags-wrapper {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-left: auto;
}

.camera-occupied-tag {
  flex-shrink: 0;
}
</style>