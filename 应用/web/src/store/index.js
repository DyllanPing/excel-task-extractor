import Vue from 'vue'
import Vuex from 'vuex'
import getters from "@/store/getters"
import route from "@/store/modules/route"
import user from "@/store/modules/user"
Vue.use(Vuex)

const store = new Vuex.Store({
  modules: {
    route,
    user,
  },
  getters
})

export default store
