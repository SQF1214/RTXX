export const routerMap = {
  // 租户管理
  tenant: () => import('@/views/tenantManage/index'),

  // 系统配置
  department: () => import('@/views/system/department'),
  user: () => import('@/views/system/user'),
  userGroup: () => import('@/views/system/userGroup'),
  role: () => import('@/views/system/role'),
  dictionary: () => import('@/views/system/dictionary'),
  log: () => import('@/views/system/log'),
  message: () => import('@/views/system/message'),
  process: () => import('@/views/system/process'),
  blacklist: () => import('@/views/system/blacklist'),
  rtemConfig: () => import('@/views/system/rtemConfig'),
  operation: () => import('@/views/system/operation'),
  workTeam: () => import('@/views/system/workTeam'),

  RTMC: () => import('@/views/analyse/RTMC'),
  RTEM: () => import('@/views/analyse/RTEM'),
  dataConfig: () => import('@/views/config/dataConfig/index'),
  alertConfig: () => import('@/views/config/alertConfig/index'),
  noticeConfig: () => import('@/views/config/noticeConfig/index'),
  analyseConfig: () => import('@/views/config/analyseCardConfig/index'),
  currentAlert: () => import('@/views/alert/currentAlert/index'),
  historyAlert: () => import('@/views/alert/historyAlert/index'),
  //设备页面
  mix: () => import('@/views/equipment/mix'),
  ext: () => import('@/views/equipment/ext'),
  audioConfig: () => import('@/views/system/audioConfig/index'),
  alertAnalyse: () => import('@/views/alert/alertAnalyse/index'),
  logAnalyse: () => import('@/views/analyse/logAnalyse/index'),
  faultSnapshot: () => import('@/views/analyse/faultSnapshot/index'),
}
