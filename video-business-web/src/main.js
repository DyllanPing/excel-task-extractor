import Vue from 'vue'
import App from '@/App.vue'
// 路由
import router from '@/router'
// 仓库
import store from "@/store"
// 插件
import '@/plugins'
// // 路由拦截
import '@/router/permission'
// 全局样式
import '@/assets/style/index.scss'

Vue.prototype.$eventBus = new Vue();

new Vue({
  router,
  store,
  render: h => h(App),
}).$mount('#app')
