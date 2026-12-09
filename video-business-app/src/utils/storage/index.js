import { vuexStore } from "@/utils/constant";
import { base64 } from "@/utils/cryption";
// 存储变量名
const storageKey = "storage_data";
// 存储节点变量名
const storageNodeKeys = Object.values(vuexStore);

/**
 * 获取存储数据
 * @returns {object} 解密后的数据
 */
const getStorageData = () => {
  // 1. 获取存储数据
  const storageData = uni.getStorageSync(storageKey) || {};
  // 2. 解密
  try {
    return JSON.parse(base64.de(storageData));
  } catch (e) {
    return {};
  }
};

const storage = {
  /**
   * 设置存储变量
   * @param key 键
   * @param value 值
   */
  set: function (key, value) {
    if (storageNodeKeys.indexOf(key) !== -1) {
      const storageValue = getStorageData();
      storageValue[key] = value;
      uni.setStorageSync(storageKey, base64.en(JSON.stringify(storageValue)));
    }
  },
  /**
   * 获取存储变量
   * @param key 键
   * @returns {*|string} 值，如果不存在，则返回空字符串
   */
  get: function (key) {
    // 存储的数据
    const storageValue = getStorageData();
    return storageValue[key] || "";
  },
  /**
   * 删除存储变量
   * @param key 键
   */
  remove: function (key) {
    const storageValue = getStorageData();
    delete storageValue[key];
    uni.setStorageSync(storageKey, storageValue);
  },
  /**
   * 清空存储变量
   */
  clean: function () {
    uni.removeStorageSync(storageKey);
  },
};

export default storage;
