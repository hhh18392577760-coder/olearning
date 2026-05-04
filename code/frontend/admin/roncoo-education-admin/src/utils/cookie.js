import Cookies from 'js-cookie'
import { TOKEN_KEY } from '@/utils/constants/system'

const REFRESH_TOKEN_KEY = `${TOKEN_KEY}_REFRESH`
const TOKEN_EXPIRES_AT_KEY = `${TOKEN_KEY}_EXPIRES_AT`

/**
 * 单位：天
 */
const TokenExpiresTime = 1

export function setToken(token, refreshToken, expiresIn, refreshExpiresIn) {
  if (refreshToken) {
    Cookies.set(REFRESH_TOKEN_KEY, refreshToken, {
      expires: refreshExpiresIn ? refreshExpiresIn / 86400 : 7
    })
  }
  if (expiresIn) {
    Cookies.set(TOKEN_EXPIRES_AT_KEY, String(Date.now() + expiresIn * 1000), {
      expires: TokenExpiresTime
    })
  }
  return Cookies.set(TOKEN_KEY, token, {
    expires: TokenExpiresTime
  })
}

export function getToken() {
  return Cookies.get(TOKEN_KEY)
}

export function getRefreshToken() {
  return Cookies.get(REFRESH_TOKEN_KEY)
}

export function isTokenExpiringSoon() {
  const expiresAt = Number(Cookies.get(TOKEN_EXPIRES_AT_KEY))
  return Boolean(expiresAt && expiresAt - Date.now() <= 60 * 1000)
}

export function removeToken() {
  Cookies.remove(REFRESH_TOKEN_KEY, {
    expires: 0
  })
  Cookies.remove(TOKEN_EXPIRES_AT_KEY, {
    expires: 0
  })
  return Cookies.remove(TOKEN_KEY, {
    expires: 0
  })
}
