import { getToken } from '~/utils/cookie'
import { setStorage } from '~/utils/storage'

const hiddenFirstVersionRoutes = ['/account/order', '/lecturer/list', '/lecturer/detail']

export default defineNuxtRouteMiddleware((to) => {
  if (to.path === '/index') {
    return navigateTo('/')
  }

  if (hiddenFirstVersionRoutes.some((path) => to.path.startsWith(path))) {
    return navigateTo('/')
  }

  if (to.path.startsWith('/account') && !getToken()) {
    if (process.client) {
      setStorage('history', window.location.href, 5)
    }
    return navigateTo('/login')
  }

  if (to.matched.length === 0) {
    return navigateTo('/404')
  }
})
