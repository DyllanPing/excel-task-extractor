import Vue from "vue";
import Vuex from "vuex";

Vue.use(Vuex);

const state = {
  val: ''
}
const getters = {}
const mutations = {
  handle_data(state, val) {
    state.val = val
  }
}
const actions = {}
export default new Vuex.Store({
  state,
  getters,
  mutations,
  actions,
  modules: {}
})