import axios from 'axios'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getRefreshToken, getToken, isTokenExpiringSoon, removeToken, setToken } from '@/utils/cookie.js'
import { setStorage } from '@/utils/storage.js'

// create an axios instance
const request = axios.create({
  baseURL: process.client ? '/gateway' : import.meta.env.VITE_BASE_URL,
  timeout: 60000 // request timeout
})

let refreshPromise = null

const refreshAccessToken = async () => {
  if (!process.client) {
    return null
  }
  const refreshToken = getRefreshToken()
  if (!refreshToken) {
    return null
  }
  if (!refreshPromise) {
    refreshPromise = axios({
      baseURL: '/gateway',
      url: '/user/api/users/refresh-token',
      method: 'post',
      data: { refreshToken }
    })
      .then((response) => {
        const res = response.data
        if (res.code !== 200 || !res.data?.accessToken) {
          throw response
        }
        setToken(res.data.accessToken, res.data.refreshToken, res.data.expiresIn, res.data.refreshExpiresIn)
        return res.data.accessToken
      })
      .finally(() => {
        refreshPromise = null
      })
  }
  return refreshPromise
}

// request interceptor
request.interceptors.request.use(
  async (config) => {
    if (config.url.indexOf('/auth') === -1) {
      return config
    }
    // 需要token的请求
    let token = getToken()
    if (token && isTokenExpiringSoon()) {
      token = (await refreshAccessToken()) || token
    }
    if (token) {
      config.headers['token'] = token
      config.headers['Authorization'] = `Bearer ${token}`
      return config
    }

    // 登录拦截
    ElMessageBox.confirm('请先登录', '提示', {
      confirmButtonText: '立即登录',
      showCancelButton: false,
      type: 'warning'
    }).then(() => {
      window.location.href = '/login'
    })
    setStorage('history', window.location.href, 5)
    return Promise.reject(config)
  },
  (error) => {
    console.error(error)
    return Promise.reject(error)
  }
)

// response interceptor
request.interceptors.response.use(
  async (response) => {
    const res = response.data
    //console.log('res', res)
    if (res.code && res.code === 200) {
      // 返回数据
      return Promise.resolve(res.data)
    }

    if (res.code === 301) {
      if (!response.config._retry) {
        response.config._retry = true
        const token = await refreshAccessToken()
        if (token) {
          response.config.headers['token'] = token
          response.config.headers['Authorization'] = `Bearer ${token}`
          return request(response.config)
        }
      }
      // token过期
      removeToken()
      return Promise.reject(response)
    }

    if (res.code === 302 || res.code === 303 || res.code === 304 || res.code === 305) {
      // 302token异常，303登录异常，304异地登录，305菜单过期
      ElMessageBox.confirm('异地登录', '确定登出', {
        confirmButtonText: '重新登录',
        showCancelButton: false,
        type: 'warning'
      }).then(() => {
        removeToken()
        location.reload()
      })
      return Promise.reject(response)
    }

    // 其他异常
    console.error(response)
    ElMessage.error({ message: res.msg, duration: 5 * 1000 })
    return Promise.reject(response)
  },
  (error) => {
    if (error.response && error.response.status === 500 && error.response.data.msg) {
      ElMessage.error({ message: error.response.data.msg, duration: 5 * 1000 })
    } else {
      console.error(error)
    }
    return Promise.reject(error)
  }
)

/**
 * post请求
 */
export const postRequest = (url, data = {}) => {
  return request({ url: url, data: data ? data : {}, method: 'post' })
}

/**
 * get请求
 */
export const getRequest = (url) => {
  return request({ url: url, method: 'get' })
}

/**
 * put请求
 */
export const putRequest = (url, data = {}) => {
  return request({ url: url, data: data ? data : {}, method: 'put' })
}

/**
 * delete请求
 */
export const deleteRequest = (url) => {
  return request({ url: url, method: 'delete' })
}

export const upload = (url, file, fileName, cb, cancelFun) => {
  const formData = new FormData()
  formData.append(fileName, file)
  const config = {
    onUploadProgress: (progressEvent) => {
      const percent = Number(((progressEvent.loaded / progressEvent.total) * 100).toFixed(2))
      // 计算上传进度
      if (cb) {
        cb(percent)
      }
    }
  }
  if (cancelFun) {
    config.cancelToken = new axios.CancelToken(function excutor(c) {
      cancelFun.cancel = c
    })
  }

  return request.post(url, formData, config)
}
