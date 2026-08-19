import Vue from 'vue'
import Router from 'vue-router'
import Layout from '@/layout'

Vue.use(Router)

/**
 * 在主框架之外显示
 */
const frameOut = [
  // 登录
  {
    path: '/login',
    component: () => import('@/views/login/index'),
    hidden: true,
  },
  {
    path: '/alert/hidden',
    name: 'alert',
    component: Layout,
    redirect: '/alert/currentAlert',
    hidden: true,
    meta: {
      title: '报警',
      icon: 'alert',
    },
    children: [
      {
        path: '/alert/currentAlert',
        name: 'currentAlert',
        component: () => import('@/views/alert/currentAlert/index'),
        meta: {
          title: '当前报警',
        },
        hidden: true,
        activeMenu: '/alert/currentAlert',
      },
      {
        path: '/alert/historyAlert',
        name: 'historyAlert',
        component: () => import('@/views/alert/historyAlert/index'),
        meta: {
          title: '历史报警',
        },
        hidden: true,
        activeMenu: '/alert/historyAlert',
      },
      {
        path: '/alert/currentAlertDetail',
        name: 'currentAlertDetail',
        component: () => import('@/views/alert/currentAlert/detail'),
        meta: {
          title: '当前报警详情',
        },
        hidden: true,
        activeMenu: '/alert/currentAlert',
      },
      {
        path: '/alert/historyAlertDetail',
        name: 'historyAlertDetail',
        component: () => import('@/views/alert/historyAlert/detail'),
        meta: {
          title: '历史报警详情',
        },
        hidden: true,
        activeMenu: '/alert/historyAlert',
      },
    ],
  },
  {
    path: '/analyse/RTMC-Hidden',
    name: 'Analyse',
    component: Layout,
    redirect: '/analyse/RTMC',
    hidden: true,
    meta: {
      title: '设备分析',
      icon: 'Analyse',
    },
    children: [
      {
        path: '/analyse/RTMC/detail',
        name: 'RTMC-Detail',
        component: () => import('@/views/analyse/RTMC/detail'),
        meta: {
          title: '趋势查看',
        },
        hidden: true,
        activeMenu: '/Analyse/RTMC',
      },
    ],
  },
  {
    path: '/analyse/RTEM-hidden',
    redirect: '/analyse/RTEM',
    hidden: true,
    name: 'Analyse',
    component: Layout,
    meta: {
      title: '能耗分析',
      icon: 'Analyse',
    },
    children: [
      {
        path: '/analyse/RTEM/detail',
        name: 'RTEM-Detail',
        component: () => import('@/views/analyse/RTEM/detail'),
        meta: {
          title: '趋势查看',
        },
        hidden: true,
        activeMenu: '/analyse/RTEM',
      },
      {
        path: '/analyse/RTEM/Deadload',
        name: 'Deadload',
        component: () => import('@/views/analyse/RTEM/deadload/index'),
        hidden: true,
        meta: {
          title: '大电机电力消耗分析',
        },
      },
      {
        path: '/analyse/RTEM/sku',
        name: 'sku',
        component: () => import('@/views/analyse/RTEM/SKU/index'),
        hidden: true,
        meta: {
          title: 'sku能耗分析',
        },
      },
      {
        path: '/analyse/RTEM/consumption',
        name: 'consumption',
        component: () => import('@/views/analyse/RTEM/consumption/index'),
        hidden: true,
        meta: {
          title: '电力能耗分析',
        },
      },
      {
        path: '/analyse/RTEM/caAnalysis',
        name: 'caAnalysis',
        component: () => import('@/views/analyse/RTEM/caAnalysis/index'),
        hidden: true,
        meta: {
          title: '压缩空气能耗分析',
        },
      },
      {
        path: '/analyse/RTEM/steamAnalysis',
        name: 'steamAnalysis',
        component: () => import('@/views/analyse/RTEM/steamAnalysis/index'),
        hidden: true,
        meta: {
          title: '蒸汽能耗分析',
        },
      },
    ],
  },
  {
    path: '/analyse/faultSnapshot-Hidden',
    name: 'Analyse',
    component: Layout,
    redirect: '/analyse/faultSnapshot',
    hidden: true,
    meta: {
      title: '故障快照',
      icon: 'Analyse',
    },
    children: [
      {
        path: '/analyse/faultSnapshot/edit',
        name: '故障快照',
        component: () =>
          import('@/views/analyse/faultSnapshot/children/editMain'),
        meta: {
          title: '新增故障快照',
        },
        hidden: true,
        activeMenu: '/Analyse/faultSnapshot',
      },
      {
        path: '/analyse/faultSnapshot/detail',
        name: '故障快照',
        component: () =>
          import('@/views/analyse/faultSnapshot/children/detailMain'),
        meta: {
          title: '故障详情',
        },
        hidden: true,
        activeMenu: '/Analyse/faultSnapshot',
      },
    ],
  },
  {
    path: '/config/noticeConfig-hidden',
    name: 'noticeConfig',
    component: Layout,
    redirect: '/config/noticeConfig/detail',
    hidden: true,
    children: [
      {
        path: '/config/noticeConfig/detail',
        name: 'notice-Detail',
        component: () => import('@/views/config/noticeConfig/detail'),
        meta: {
          title: '策略详情',
        },
        hidden: true,
        activeMenu: '/config/noticeConfig',
      },
    ],
  },
]
/**
 * 错误页面
 */
const errorPage = [
  { path: '*', component: () => import('@/views/404'), hidden: true },
]

/**
 * constantRoutes
 * 没有权限要求的基本页面
 * 可以访问所有角色
 */
export const constantRoutes = [
  ...frameOut,
  // 404页必须放在最后！
  ...errorPage,
]

/**
 * asyncRoutes
 * 需要根据用户角色动态加载的路由
 * 如果未设置roles，则表示：该页面不需要权限
 */
// 目前前端路由数据存放在后端，暂不需
// export const asyncRoutes = [

// ]

const createRouter = () =>
  new Router({
    mode: 'hash', // history mode require service support
    scrollBehavior: () => ({ y: 0 }),
    routes: constantRoutes,
  })

const router = createRouter()

export function resetRouter() {
  const newRouter = createRouter()
  router.matcher = newRouter.matcher // reset router
}

export default router
