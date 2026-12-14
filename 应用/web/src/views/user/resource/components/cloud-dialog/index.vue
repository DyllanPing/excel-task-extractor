<template>
  <vbw-dialog
    :title="cloudTitle"
    :visible="visible"
    @cancel="onCancel"
    :width="'500px'"
    cancelText="关闭"
    confirmText=""
  >
    <el-form
      inline
      :model="cloudDeviceForm"
      ref="cloudDeviceForm"
      label-width="85px"
    >
      <el-form-item label="资源包信息">
        <el-input
          v-model="cloudDeviceForm.resourceInfo"
          disabled
          size="default"
        />
      </el-form-item>
      <el-form-item label="有效期">
        <el-input
          v-model="cloudDeviceForm.expireTime"
          disabled
          size="default"
        />
      </el-form-item>
      <el-form-item label="绑定设备">
        <el-input
          v-model="cloudDeviceForm.deviceDetail"
          disabled
          size="default"
        />
      </el-form-item>
    </el-form>
  </vbw-dialog>
</template>

<script>
export default {
  name: "CloudDialog",

  data() {
    return {
      // 弹窗标题
      cloudTitle: "",
      // 资源包id
      resourceId: "",
      // 绑定云存设备表单
      cloudDeviceForm: {
        // 资源包名称
        resourceInfo: "",
        // 有效期
        expireTime: "",
        // 绑定设备（详情）
        deviceDetail: "",
        // 绑定设备
        deviceName: "",
      },
      // 绑定云存设备弹窗是否显示
      visible: false,
    };
  },
  methods: {
    /**
     * 打开详情弹窗
     * @param {*} row 当前行
     */
    openDetailDialog(row) {
      this.visible = true;
      this.cloudTitle = "详情";
      // 资源包信息回显
      this.cloudDeviceForm.resourceInfo = row.cloudRecordDays + "天云存储";
      // 有效期回显
      this.cloudDeviceForm.expireTime = row.startDate + "-" + row.endDate;
      // 绑定设备回显
      this.cloudDeviceForm.deviceDetail = row.equipmentName;
    },
    /**
     * 关闭云存详情框
     */
    onCancel() {
      this.visible = false;
    },
  },
};
</script>
