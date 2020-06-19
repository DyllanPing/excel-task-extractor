import {
  requestUrl
} from "@/api/request_url.js";
import {
  loadTableData
} from "@/api/common.js";

let tableLoadData = {
  data() {
    return { //表单数据
      loading: true,
      t_config: {
        t_head: [{
          label: String,
          field: String,
          column_type: String, //"slot",
          slot_name: String,
          width: new Number
        }, ],
        selection: Boolean,
        request_data: {
          url: String
        }
      },
      total: new Number,
      tableData: []
    }
  },

  methods: {
    tableLoadData(sub_data) {
      this.loading = true
      let requestJson = this.t_config.request_data
      Object.assign(requestJson.data, sub_data);
      console.log(requestJson);
      let requestData = {
        url: requestUrl[requestJson.url],
        method: requestJson.method,
        data: requestJson.data
      }
      loadTableData(requestData).then(response => {
        console.log(response);
        let responseData = response.data.data.data;
        if (responseData && responseData.length > 0) {
          // 赋值
          this.tableData = responseData
          // 数据统计
          this.total = response.data.data.total
        } else {
          // 赋值
          this.tableData = responseData
        }
        this.loading = false
      }).catch(error => {})
    }
  },
  mounted() {
    this.tableLoadData()
  }
}
export default tableLoadData;