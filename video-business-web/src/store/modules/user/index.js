import { getInfo, loginCaptcha, loginPhone, logout, updatePassword, getOwnerList, switchIdentity } from "@/api/login";
import { getPermissionList } from "@/api/common";
import { rsa } from "@/utils/cryption";
import { setToken, removeToken } from "@/utils/token";

/**
 * @author likj36
 * @time 2024/8/20
 * @description 用户存储
 */
const user = {
  state: {
    // 用户名
    username: "",
    // 用户所属地区 id，六位字符串，来自 getInfo
    regionId: "",
    // 字典
    dict: {
      // 在线离线状态字典
      onlineStatus: {},
    },
    // 用户权限列表
    permissionList: [],
    // 当前用户所有的监控集合
    allUserMonitors:[],
    isCityAccount: 0,
    // 企业列表（多企业切换）
    ownerList: [],
    // 是否显示企业选择弹窗
    showOwnerDialog: false,
    // 选中的企业 id
    selectedOwnerId: "",
    // 切换企业 loading
    switchLoading: false,
    // 企业列表 loading
    ownerListLoading: false,
    // 是否已选择过企业（选择后不再弹出）
    hasSelectedOwner: false,
  },
  mutations: {
    SET_USERNAME(state, username) {
      state.username = username;
    },
    SET_REGION_ID(state, regionId) {
      state.regionId = regionId;
    },
    SET_DICT(state, dict) {
      state.dict = dict;
    },
    SET_PERMISSION_LIST(state, permissionList) {
      state.permissionList = permissionList;
    },
    SET_ALLUSERMONITORS(state, allUserMonitors) {
      state.allUserMonitors = allUserMonitors;
    },
    SWITCH_IS_CITY_ACCOUNT(state, isCityAccount) {
      state.isCityAccount = isCityAccount;
    },
    // 巡店管理员企业列表（多企业切换）（普通用户都要判断）
    SET_OWNER_LIST(state, ownerList) {
      state.ownerList = ownerList;
    },
    // 是否显示企业选择弹窗
    SET_SHOW_OWNER_DIALOG(state, show) {
      state.showOwnerDialog = show;
    },
    // 选中的企业 id
    SET_SELECTED_OWNER_ID(state, id) {
      state.selectedOwnerId = id;
    },
    // 切换企业 loading
    SET_SWITCH_LOADING(state, loading) {
      state.switchLoading = loading;
    },
    // 企业列表 loading
    SET_OWNER_LIST_LOADING(state, loading) {
      state.ownerListLoading = loading;
    },
    // 是否已选择过企业（选择后不再弹出）
    SET_HAS_SELECTED_OWNER(state, val) {
      state.hasSelectedOwner = val;
    },
  },
  actions: {
    /**
     *
     * @param st
     * @param data
     * @returns {Promise<unknown>}
     * @constructor
     */
    loginByCaptcha(st, data) {
      let { captcha, key, password, username } = data;
      username = rsa.en(username);
      password = rsa.en(password);
      return new Promise((resolve, reject) => {
        loginCaptcha({ captcha, key, password, username })
          .then((res) => {
            setToken(res.data);
            resolve(res);
          })
          .catch((error) => {
            reject(error);
          });
      });
    },
    /**
     * 手机号登录
     * @param st
     * @param data
     * @returns {Promise<unknown>}
     */
    loginByPhone(st, data) {
      let { code, username } = data;
      username = rsa.en(username);
      return new Promise((resolve, reject) => {
        loginPhone({ code, username })
          .then((res) => {
            setToken(res.data);
            resolve(res);
          })
          .catch((error) => {
            reject(error);
          });
      });
    },
    /**
     * 退出登录
     * @returns {Promise<unknown>}
     */
    logout() {
      return new Promise((resolve, reject) => {
        logout()
          .then((res) => {
            removeToken();
            resolve(res);
          })
          .catch((error) => {
            reject(error);
          });
      });
    },
    /**
     * 修改密码
     * @param st
     * @param data
     * @returns {Promise<unknown>}
     */
    updatePassword(st, data) {
      let { code, username, password } = data;
      username = rsa.en(username);
      password = rsa.en(password);
      return new Promise((resolve, reject) => {
        updatePassword({ code, username, password })
          .then((res) => {
            resolve(res);
          })
          .catch((error) => {
            reject(error);
          });
      });
    },
    /**
     * 获取用户信息
     * @param commit
     * @param dispatch
     * @returns {Promise<unknown>}
     */
    getUserInfo({ commit, dispatch }) {
      return new Promise((resolve, reject) => {
        getInfo()
          .then((res) => {
            const { username, dict, regionId , isCityAccount } = res.data;
            commit("SET_USERNAME", rsa.de(username));
            commit('SWITCH_IS_CITY_ACCOUNT', isCityAccount )
            commit("SET_DICT", dict);
            if (regionId !== undefined && regionId !== null) {
              commit("SET_REGION_ID", String(regionId));
            }
            dispatch("getRoutes");
            dispatch("getPermissionList");
            resolve(res);
          })
          .catch((error) => {
            reject(error);
          });
      });
    },
    /**
     * 获取用户权限列表
     * @param commit
     */
    getPermissionList({ commit }) {
      return new Promise((resolve, reject) => {
        getPermissionList()
          .then((res) => {
            commit("SET_PERMISSION_LIST", res.data);
            resolve();
          })
          .catch((e) => {
            reject(e);
          });
      });
    },
    /**
     * 获取企业列表
     * @param commit
     * @param state
     * @param shouldShowDialog 是否在满足条件时自动显示弹窗
     */
    fetchOwnerList({ commit, state }, shouldShowDialog = false) {
      commit("SET_OWNER_LIST_LOADING", true);
      return new Promise((resolve) => {
        getOwnerList()
          .then((res) => {
            const list = res?.data || [];
            commit("SET_OWNER_LIST", list);
            // 仅当 shouldShowDialog=true 且用户未选择过、多个企业时弹窗
            if (shouldShowDialog && Array.isArray(list) && list.length > 1 && !state.hasSelectedOwner) {
              commit("SET_SHOW_OWNER_DIALOG", true);
            }
            resolve(list);
          })
          .catch(() => {
            commit("SET_OWNER_LIST", []);
            resolve([]);
          })
          .finally(() => {
            commit("SET_OWNER_LIST_LOADING", false);
          });
      });
    },
    /**
     * 切换企业身份
     * @param commit
     * @param id 企业 id
     */
    switchOwner({ commit }, id) {
      commit("SET_SWITCH_LOADING", true);
      return new Promise((resolve, reject) => {
        switchIdentity({ roleRecordId: id })
          .then((res) => {
            commit("SET_SHOW_OWNER_DIALOG", false);
            commit("SET_HAS_SELECTED_OWNER", true);
            commit("SET_SELECTED_OWNER_ID", id);
            resolve(res);
          })
          .catch((error) => {
            reject(error);
          })
          .finally(() => {
            commit("SET_SWITCH_LOADING", false);
          });
      });
    },
  },
};

export default user;
