let pagination = {
  data() {
    return {
      t_config: {
        pagination_config: {
          paginationLayout: "total, sizes, prev, pager, next, jumper",
          paginationShow: true,
          currentPage: new Number,
          pageSize: new Number,
          pageSizes: new Number
        },
      },

    }
  },
  mounted() {
    let p = this.t_config.pagination_config
    let r = this.t_config.request_data.data
    p.pageSizes = p.pageSize = r.pageSize
    p.currentPage = r.pageNumber
  },
  methods: {
    handleSizeChange(val) {
      this.t_config.pagination_config.pageSize = this.t_config.request_data.data.pageSize = val
      this.tableLoadData()
    },
    handleCurrentChange(val) {
      this.t_config.pagination_config.currentPage = this.t_config.request_data.data.pageNumber = val
      this.tableLoadData()
    }
  }
}
export default pagination;