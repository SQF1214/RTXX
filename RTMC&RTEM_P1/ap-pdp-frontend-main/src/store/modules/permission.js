import { constantRoutes } from '@/router'
import Layout from '@/layout'
import { routerMap } from '@/router/routerMap' // 获取路由组件表
import { treeData } from '@/utils'
/**
 * 过滤异步路由表
 * @param menuInfos asyncRoutes
 */

function filterAsyncRouter(asyncRouterMap) { // 遍历后台传来的路由字符串，转换为组件对象
  const accessedRouters = asyncRouterMap.filter(route => {
    if (route.component) {
      if (route.component === 'Layout') {
        route.component = Layout
      } else {
        route.component = routerMap[route.component]
      }
    }
    if (route.children?.length) {
      route.children = filterAsyncRouter(route.children)
    }
    return true
  })
  return accessedRouters
}
export function filterAsyncRoutes(roleList, username) {
  // 合并所有角色的 menuInfos
  const menuMap = new Map()
  roleList.forEach(role => {
    (role.menuInfos || []).forEach(menu => {
      // 用 menuId 做唯一标识
      if (!menuMap.has(menu.menuId)) {
        menuMap.set(menu.menuId, menu)
      }
    })
  })
  const menuInfos = Array.from(menuMap.values())
  menuInfos.sort((a, b) => a.orderNum - b.orderNum)

  const arr = []
  try {
    for (let i = 0; i < menuInfos.length; i++) {
      if (menuInfos[i].ext) {
        const ext = eval('(' + menuInfos[i].ext + ')')
        const map = {
          menuId: menuInfos[i].menuId,
          parentId: menuInfos[i].parentId
        }
        const obj = Object.assign(map, ext)
        arr.push(obj)
      }
    }
  } catch (err) {
    console.log('error:', err)
  }

  // 根据用户权限获取的路由
  const data = filterAsyncRouter(treeData(arr, 'menuId', 'parentId', 'children'))

  const defaults = [
    {
      path: '/',
      component: Layout,
      redirect: to => {
        return data[0]?.path
      }
    }
  ]

  return data.concat(defaults)
}

const state = {
  routes: [],
  addRoutes: []
}

const mutations = {
  SET_ROUTES: (state, routes) => {
    state.addRoutes = routes
    state.routes = constantRoutes.concat(routes)
  }
}

const actions = {
  generateRoutes({ commit }, userInfo) {
    return new Promise(resolve => {
      const accessedRoutes = filterAsyncRoutes(userInfo.roleList, userInfo.username)
      commit('SET_ROUTES', accessedRoutes)
      resolve(accessedRoutes)
    })
  }
}

export default {
  namespaced: true,
  state,
  mutations,
  actions
}
