const HIDDEN_MENU_COMPONENTS = [
  '/common/order',
  '/system/app',
  '/common/zone',
  '/common/zone/course',
  '/common/carousel',
  '/common/navigation',
  '/common/link',
  '/users/record/order',
  '/users/record/account',
  '/users/record/consumeform',
  '/course/record/order'
]

const HIDDEN_MENU_PATHS = [
  '/common/order',
  '/system/app',
  '/common/zone',
  '/common/carousel',
  '/common/navigation',
  '/common/link'
]

function normalizePath(value) {
  return (value || '').replace(/\\/g, '/').replace(/\.vue$/i, '').toLowerCase()
}

export function isFirstVersionHiddenMenu(menu) {
  const component = normalizePath(menu?.component)
  const path = normalizePath(menu?.path)
  return HIDDEN_MENU_COMPONENTS.some((item) => component.includes(item)) || HIDDEN_MENU_PATHS.some((item) => path === item || path.startsWith(item + '/'))
}

export function filterFirstVersionMenus(menuList = []) {
  return menuList
    .filter((menu) => !isFirstVersionHiddenMenu(menu))
    .map((menu) => ({
      ...menu,
      children: filterFirstVersionMenus(menu.children || [])
    }))
}
