import { getInfo, loginCaptcha, loginPhone, logout, updatePassword, updatePhone as updatePhoneRequest, checkCode, isYunwangxiaowei } from "@/api/login";
import { aes, rsa } from "@/utils/cryption";
import { setToken, removeToken } from "@/utils/token";
import storage from "@/utils/storage";
import { vuexStore } from "@/utils/constant";
import tab from "@/plugins/tab";
import { getPermissionList } from "@/api/mine/group";

/**
 * @author likj36
 * @time 2024/8/26
 * @description 用户存储
 */
const user = {
  state: {
    username: storage.get(vuexStore.username),
    profilePic: storage.get(vuexStore.profilePic),
    // 是否云网小微用户（仅用于入口显隐，storage 对 falsy 会回空串，故用 1 持久化）
    isYunwangxiaowei: storage.get(vuexStore.isYunwangxiaowei) === 1,
    // 字典
    dict: {
      // 在线离线状态字典
      onlineStatus: {},
    },
    // 用户权限列表
    permissionList: [],
  },
  mutations: {
    SET_USERNAME(state, username) {
      state.username = username;
      storage.set(vuexStore.username, username);
    },
    SET_PROFILE_PIC(state, profilePic) {
      state.profilePic = profilePic;
      storage.set(vuexStore.profilePic, profilePic);
    },
    SET_DICT(state, dict) {
      state.dict = dict;
    },
    SET_PERMISSION_LIST(state, permissionList) {
      state.permissionList = permissionList;
    },
    SET_IS_YUNWANGXIAOWEI(state, flag) {
      state.isYunwangxiaowei = !!flag;
      storage.set(vuexStore.isYunwangxiaowei, flag ? 1 : "");
    },
  },
  actions: {
    /**
     * 验证码登录
     * @param dispatch
     * @param data
     * @returns {Promise<unknown>}
     * @constructor
     */
    loginByCaptcha({ dispatch }, data) {
      let { captcha, key, password, username } = data;
      username = rsa.en(username);
      password = rsa.en(password);
      return new Promise((resolve, reject) => {
        loginCaptcha({ captcha, key, password, username })
          .then((res) => {
            setToken(res.data);
            dispatch("getUserInfo")
              .then(() => {
                resolve();
              })
              .catch((error) => {
                reject(error);
              });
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
    loginByPhone({ dispatch }, data) {
      let { code, username } = data;
      username = rsa.en(username);
      return new Promise((resolve, reject) => {
        loginPhone({ code, username })
          .then((res) => {
            setToken(res.data);
            dispatch("getUserInfo")
              .then(() => {
                resolve();
              })
              .catch((error) => {
                reject(error);
              });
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
            storage.clean();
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
     * 修改手机号
     * @param st
     * @param data
     * @returns {Promise<unknown>}
     */
    updatePhone(st, data) {
      const { code, newPhone } = data;
      return new Promise((resolve, reject) => {
        updatePhoneRequest({ code, newPhone: rsa.en(newPhone) })
          .then((res) => {
            resolve(res);
          })
          .catch((error) => {
            reject(error);
          });
      });
    },
    /**
     * 校验验证码
     * @param st
     * @param data
     * @returns {Promise<unknown>}
     */
    checkCode(st, data) {
      let { code, username } = data;
      username = rsa.en(username);
      return new Promise((resolve, reject) => {
        checkCode({ code, username })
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
     * @param isJump 是否跳转到首页
     * @returns {Promise<unknown>}
     */
    getUserInfo({ commit, dispatch }, isJump = true) {
      return new Promise((resolve, reject) => {
        getInfo()
          .then((res) => {
            const { username, profilePic, dict } = res.data;
            commit("SET_USERNAME", rsa.de(username));
            commit("SET_DICT", dict);
            // 默认头像
            uni.getImageInfo({
              src: profilePic,
              success: () => {
                commit("SET_PROFILE_PIC", profilePic);
              },
              fail: () => {
                commit("SET_PROFILE_PIC", "/static/images/common/profile_pic.png");
              },
            });
            dispatch("getPermissionList");
            dispatch("fetchYunwangxiaowei");
            // 跳转首页
            if (isJump) tab.switchTab("/pages/device/index");
            resolve(res);
          })
          .catch((error) => {
            reject(error);
          });
      });
    },
    /**
     * 拉取云网小微用户标识（展示用，失败按非云网小微处理）
     */
    fetchYunwangxiaowei({ commit }) {
      return isYunwangxiaowei()
        .then((res) => {
          commit("SET_IS_YUNWANGXIAOWEI", res.data === true);
        })
        .catch(() => {
          commit("SET_IS_YUNWANGXIAOWEI", false);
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
  },
};

export default user;
