/**
 * 消息提示方法
 */
/**
 * 提示消息
 * @param content 消息内容
 */
export function toast(content) {
  return new Promise((resolve, reject) => {
    uni.showToast({
      icon: 'none',
      title: content,
      success: res => {
        resolve(res)
      },
      fail: err => {
        reject(err)
      }
    })
  })
}

/**
 * 打开遮罩层
 * @param content 消息内容
 */
export function loading(content) {
  return new Promise((resolve, reject) => {
    uni.showLoading({
      title: content,
      icon: 'none',
      mask: true,
      success: res => {
        resolve(res)
      },
      fail: err => {
        reject(err)
      }
    })
  })
}

/**
 * 关闭遮罩层
 */
export function closeLoading() {
  uni.hideLoading()
}

/**
 * 显示模态弹窗
 * @param content 提示的标题
 */
export function showConfirm(content) {
  return new Promise((resolve, reject) => {
    uni.showModal({
      title: '提示',
      content: content,
      cancelText: '取消',
      confirmText: '确定',
      success: (res) => {
        resolve(res)
      },
      fail: err => {
        reject(err)
      }
    })
  })
}
