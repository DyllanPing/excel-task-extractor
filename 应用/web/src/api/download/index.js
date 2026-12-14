/**
 * @author likj36
 * @time 2024/8/22
 * @description 下载页
 */
import request from '@/utils/request'

/**
 * 账号密码登录
 * @returns {*}
 */
export function getAppUrl() {
  return request({
    url: '/login/getAppUrl',
    method: 'get',
  })
}
