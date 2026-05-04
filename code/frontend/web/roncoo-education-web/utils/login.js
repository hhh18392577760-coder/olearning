import { loginApi } from '@/api/login'
import { userApi } from '@/api/user'
import { getRefreshToken, getToken, setToken, removeToken } from '@/utils/cookie'
import { setStorage, getStorage } from '@/utils/storage'

export const login = async (loginResp) => {
  const token = loginResp?.accessToken || loginResp?.token || loginResp
  setToken(token, loginResp?.refreshToken, loginResp?.expiresIn, loginResp?.refreshExpiresIn)
  try {
    const userInfo = await userApi.getUserInfo()
    setStorage('CurrentUser', userInfo, 60)
  } catch (error) {
    console.error(error)
  }
  const history = getStorage('history')
  if (history) {
    window.location.href = history
    setStorage('history', '')
  } else {
    window.location.href = '/'
  }
}

export const logout = async () => {
  try {
    await loginApi.logout({
      accessToken: getToken(),
      refreshToken: getRefreshToken()
    })
  } finally {
    removeToken()
    setStorage('CurrentUser', '')
  }
}
