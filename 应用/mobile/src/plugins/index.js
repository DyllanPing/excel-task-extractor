import tab from '@/plugins/tab'
import {
  toast,
  closeLoading,
  loading,
  showConfirm
} from "@/plugins/message"

export default {
  install(Vue) {
    // 页签操作
    Vue.prototype.$tab = tab
    // 模态框对象
    Vue.prototype.$message= {
      toast,
      closeLoading,
      loading,
      showConfirm
    }
  }
}
