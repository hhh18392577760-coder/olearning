import { getRequest, postRequest } from '@/utils/request'

export const loginApi = {
  getWebsite: () => {
    return getRequest('/system/api/sys/config/website')
  },
  getCodeImg: () => {
    return getRequest('/system/api/common/code')
  },
  login: (data) => {
    return postRequest('/system/admin/login/password', data)
  },
  refreshToken: (data) => {
    return postRequest('/system/admin/login/refresh-token', data)
  },
  logout: (data) => {
    return postRequest('/system/admin/login/logout', data)
  },
  getUserInfo: () => {
    return getRequest('/system/admin/sys/user/current')
  }
}
