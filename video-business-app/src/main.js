import Vue from 'vue'
import App from './App'
// 仓库
import store from '@/store'
// 插件
import plugins from '@/plugins'
Vue.use(plugins)
// 路由拦截
import './permission'

import uView from "uview-ui";
Vue.use(uView);

Vue.config.productionTip = false
Vue.prototype.$store = store

App.mpType = 'app'

const app = new Vue({
  ...App
})

app.$mount()
