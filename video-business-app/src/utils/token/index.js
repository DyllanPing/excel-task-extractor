import { base64 } from "@/utils/cryption";
/**
 * token的存储、获取、移除
 */
const TokenKey = "App-Token";

/**
 * 获取token
 * @returns {any}
 */
export function getToken() {
  const token = uni.getStorageSync(TokenKey);
  if (token) {
    try {
      return base64.de(token);
    } catch (e) {
      console.log("请不要修改浏览器本地的token");
    }
  }
}

/**
 * 设置token
 * @param token
 */
export function setToken(token) {
  uni.setStorageSync(TokenKey, base64.en(token));
}

/**
 * 移除token
 */
export function removeToken() {
  uni.removeStorageSync(TokenKey);
}
