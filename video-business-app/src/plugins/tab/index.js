/**
 * 页面跳转
 */
const list = [
  // 保留当前页面，跳转到应用内的某个页面
  "navigateTo",
  // 关闭当前页面，跳转到应用内的某个页面
  "redirectTo",
  // 关闭所有页面，打开到应用内的某个页面
  "reLaunch",
  // 跳转到tabBar页面，并关闭其他所有非tabBar页面
  "switchTab"
]

export default {
  // 页面跳转
  ...list.reduce((pre, item) => {
    pre[item] = (url) => {
      return new Promise((resolve, reject) => {
        uni[item]({
          url: url,
          success: res => {
            resolve(res)
          },
          fail: err => {
            reject(err)
          }
        })
      })
    }
    return pre
  }, {}),
  /**
   * 关闭当前页面，返回上一页面或多级页面。
   * @param {number} delta 返回的页面数，如果 delta 大于现有页面数，则返回到首页。
   * @returns {Promise} Promise
   */
  navigateBack(delta = 1) {
    return new Promise((resolve, reject) => {
      uni.navigateBack({
        delta,
        success: res => {
          resolve(res)
        },
        fail: err => {
          reject(err)
        }
      })
    })
  },
  /**
   * 返回页面栈中已存在的指定页面，不存在时使用 reLaunch 兜底。
   * @param {string} url 目标页面路径，可携带参数
   * @returns {Promise} Promise
   */
  backTo(url) {
    const route = url.split("?")[0].replace(/^\//, "")
    const pages = getCurrentPages()
    const index = pages.findIndex(page => page.route === route)
    if (index === -1) return this.reLaunch(url)
    const delta = pages.length - 1 - index
    if (delta <= 0) return Promise.resolve()
    return this.navigateBack(delta)
  }
}
