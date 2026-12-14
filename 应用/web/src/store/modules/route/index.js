import
  router,
  {
    constantRoutes,
    userRoutes,
    adminRoutes,
    countyRoutes,
    cityRoutes
  }
from "@/router"

const route = {
  state: {
    // 项目路由
    routes: [],
  },
  mutations: {
    SET_ROUTES(state, routes) {
      state.routes = routes
    },
  },
  actions: {
    getRoutes({ commit, getters }) {
      return new Promise((resolve) => {
        // 根据用户权限获取路由
        let accessedRouters

        if (getters.isAdmin) {
          accessedRouters = [...adminRoutes]
        } else if (getters.isCityAccount == 1) {
          accessedRouters = [...cityRoutes]
        } else if (getters.isCityAccount == 2) {
          accessedRouters = [...countyRoutes]
        } else {
          accessedRouters = [...userRoutes]
        }
        // 添加路由
        router.addRoutes([
          ...accessedRouters,
          // 其他路由跳转404
          {
            path: '*',
            redirect: '/404',
            hidden: true
          }
        ])
        const routes = [...constantRoutes, ...accessedRouters]
        console.log('routes', routes )
        commit('SET_ROUTES', routes)
        resolve()
      })
    },
  },
}

export default route
