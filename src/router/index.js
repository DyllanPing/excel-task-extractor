import Vue from "vue";
import VueRouter from "vue-router";
import Home from "../views/Home.vue";

import home_page from "../views/main_container/home_page/home_page.vue";

//workbench
import workbench from "../views/main_container/workbench/index.vue";
import content_reporting from "../views/main_container/workbench/content_reporting/content_reporting.vue";
import account_recharge from "../views/main_container/workbench/account_recharge/account_recharge.vue";
import account_index from "../views/main_container/workbench/account_recharge/index.vue";
//message
import message from "../views/main_container/message/message.vue";

//handle
import handle from "../views/main_container/handle/index.vue";
import info from "../views/main_container/handle/info/info.vue";
import group from "../views/main_container/handle/group/group.vue";
Vue.use(VueRouter);

const routes = [{
    path: "/",
    // redirect: "/login"
    redirect: "/Home"
  },
  {

    path: "/Home",
    name: "Home",
    redirect: "/home_page",
    component: Home,
    children: [{
        path: "/home_page",
        name: "home_page",
        meta: {
          label: "首页",
          icon: "el-icon-s-help",
        },
        component: home_page,
      }, {
        path: "/workbench",
        name: "workbench",
        meta: {
          label: "工作台",
          icon: "el-icon-s-platform",
        },
        component: workbench,
        children: [{
            path: "/workbench/content_reporting",
            name: "content_reporting",
            meta: {
              label: "内容报备",
              icon: "el-icon-discount",
            },
            component: content_reporting
          },
          {
            path: "/workbench/account_recharge",
            name: "account_recharge",
            meta: {
              label: "账号充值",
              icon: "el-icon-sold-out",
            },
            component: account_recharge,
          },
          {
            path: "/workbench/account_recharge/index",
            name: "account_index",
            hidde: true,
            meta: {
              label: "账号充值-详情",
              icon: "el-icon-discount",
            },
            component: account_index
          }
        ],
      },
      {
        path: "/message",
        name: "message",
        meta: {
          label: "消息中心",
          icon: "el-icon-message-solid",
        },
        component: message,
      },
      {
        path: "/handle",
        name: "handle",
        meta: {
          label: "处理中心",
          icon: "el-icon-s-tools",
        },
        component: handle,
        children: [{
            path: "/handle/group",
            name: "group",
            meta: {
              label: "群发短信",
              icon: "el-icon-message",
            },
            component: group
          },
          {
            path: "/handle/info",
            name: "info",
            meta: {
              label: "账号信息",
              icon: "el-icon-files",
            },
            component: info
          }
        ]
      },
    ]
  }
];

const router = new VueRouter({
  mode: "history",
  base: process.env.BASE_URL,
  routes
});
const originalPush = VueRouter.prototype.push
VueRouter.prototype.push = function push(location) {
  return originalPush.call(this, location).catch(err => err)
}
export default router