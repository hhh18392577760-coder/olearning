import { cloneDeep, isEmpty } from 'lodash'
import { defineStore } from 'pinia'
import { removeToken } from '@/utils/cookie'
import { filterFirstVersionMenus } from '@/utils/enterprise-scope'

export const useUserStore = defineStore({
  id: 'user',
  state: () => ({
    mobile: '',
    realName: '',
    routerList: [],
    menuList: [],
    permissionList: [],
    breadcrumbMap: new Map()
  }),
  getters: {
    getMobile(state) {
      return state.mobile
    },
    getRealName(state) {
      return state.realName
    },
    getRouterList(state) {
      return state.routerList
    },
    getMenuList(state) {
      return state.menuList
    },
    getPermissionList(state) {
      return state.permissionList
    },
    getBreadcrumbMap(state) {
      return state.breadcrumbMap
    }
  },
  actions: {
    // 登录操作
    login(data) {
      const routerList = filterFirstVersionMenus(data.routerList || data.menus || [])
      const menuList = filterFirstVersionMenus(data.menuList || data.menus || [])
      const permissionList = data.permissionList || data.permissions || []
      this.mobile = data.mobile || data.account || ''
      this.realName = data.realName || data.nickname || data.account || ''
      this.routerList = routerList
      this.menuList = menuList
      this.permissionList = permissionList
      this.breadcrumbMap = buildBreadcrumbMap(menuList)
    },

    // logout
    logout() {
      this.routerList = []
      this.menuList = []
      this.breadcrumbMap = new Map()
      removeToken()
    }
  }
})

/**
 * 构建菜单父级集合，面包屑导航
 */
function buildBreadcrumbMap(menuList) {
  let breadcrumbMaps = new Map()
  recursiveMap(menuList, [], breadcrumbMaps)
  return breadcrumbMaps
}
function recursiveMap(menuList, parentList, breadcrumbMaps) {
  for (const e of menuList) {
    if (e.parentId === 0) {
      parentList = []
    }
    let menuIdStr = e.id.toString()
    let cloneParentList = cloneDeep(parentList)
    cloneParentList.push({ id: menuIdStr, title: e.menuName })
    breadcrumbMaps.set(menuIdStr, cloneParentList)
    if (!isEmpty(e.children)) {
      // 递归
      recursiveMap(e.children, cloneParentList, breadcrumbMaps)
    }
  }
}
