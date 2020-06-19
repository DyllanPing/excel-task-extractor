import Vue from "vue";

import ElementUI from "element-ui"; //引入element-ui组件
import "element-ui/lib/theme-chalk/index.css"; //引入element-ui样式
import SvgIcon from '@/components/SvgIcon/index.vue' //引入svg-icon组件

import App from "./App.vue";
import router from "./router";
import store from "./store";

Vue.use(ElementUI); //全局注册element-ui
Vue.component('SvgIcon', SvgIcon) //全局注册icon-svg
Vue.config.productionTip = false;

import base from './utils/base'
Vue.use(base);

new Vue({
  router,
  store,
  render: h => h(App)
}).$mount("#app")