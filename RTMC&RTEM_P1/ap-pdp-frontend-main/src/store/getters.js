const getters = {
  lan: state => state.language.lan,
  sidebar: state => state.app.sidebar,
  device: state => state.app.device,
  token: state => state.user.token,
  avatar: state => state.user.avatar,
  name: state => state.user.name,
  roles: state => state.user.roles,
  roleList: state => state.user.roleList,
  permission_routes: state => state.permission.routes,
  addRoutes: state => state.permission.addRoutes,
  menuInfos: state => state.user.menuInfos,
  flag: state => state.user.flag,
  leftNavState: state => state.user.leftNavState,
  baseIp: state => state.user.baseIp,
  userId: state => state.user.userId,
  permissions: state => state.user.permissions,

  legendList: state => state.map.legendList,
  pustLegendList: state => state.map.pustLegendList,
  mapStatus: state => state.map.mapStatus,
  listTab: state => state.map.listTab,
  devList: state => state.map.devList,
  pointList: state => state.map.pointList

}
export default getters
