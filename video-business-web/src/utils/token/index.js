import {base64} from "@/utils/cryption"
/**
 * token的存储、获取、移除
 */
const authToken = "authToken";

/**
 * 从本地存储中获取token
 * @returns {string} token
 */
export function getToken() {
  const token = window.localStorage.getItem(authToken)
  if(token) {
    try {
      return base64.de(token)
    }catch (e) {
      console.log("请不要修改浏览器本地的token")
    }
  }
}

/**
 * 将token存储到本地存储中
 * @param token
 */
export function setToken(token) {
  window.localStorage.setItem(authToken, base64.en(token));
}

/**
 * 将token从本地存储中移除
 */
export function removeToken() {
  window.localStorage.removeItem(authToken);
}
