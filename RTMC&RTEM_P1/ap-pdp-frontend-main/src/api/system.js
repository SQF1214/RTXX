import request from '@/utils/request'
const path = '/system'

// 班组管理
// 获取班组列表
export function getWorkTeamPage(data) {
  return request({
    url: `${path}/system/workTeam/page`,
    method: 'post',
    data
  })
}

// 新增/更新班组列表
export function addWorkTeam(data) {
  return request({
    url: `${path}/system/workTeam/add`,
    method: 'post',
    data
  })
}

// 删除班组
export function deleteWorkTeam(id) {
  return request({
    url: `${path}/system/workTeam/delete/${id}`,
    method: 'get'
  })
}

// 切换当前班组
export function changeWorkTeam(oldData, data) {
  return request({
    url: `${path}/system/workTeam/change?oldData=${encodeURIComponent(JSON.stringify(oldData))}`,
    method: 'post',
    data
  })
}

// 获取当前班组
export function getCurrentWorkTeam() {
  return request({
    url: `${path}/system/workTeam/getLatestLog`,
    method: 'get'
  })
}

// 获取班组人员
export function getTeamUser(data) {
  const current = data.current
  const size = data.size
  return request({
    url: `${path}/system/workTeam/teamUser/page?current=${current}&size=${size}`,
    method: 'post',
    data
  })
}

// 添加用户进班组
export function addUserToTeam(data) {
  return request({
    url: `${path}/system/workTeam/teamUser/addOrUpdateTeamUser`,
    method: 'post',
    data
  })
}

// 设置班组长
export function setTeamAdmin(data) {
  return request({
    url: `${path}/system/workTeam/teamUser/changeAdmin`,
    method: 'post',
    data
  })
}

// 删除班组人员
export function deleteTeamUser(id) {
  return request({
    url: `${path}/system/workTeam/teamUser/delete/${id}`,
    method: 'get'
  })
}


// 增加访问日志
export function addPanelLog(data) {
  return request({
    url: `${path}/system/panelLog/add`,
    method: 'post',
    data
  })
}


//* 日志分析模块 ***************/
// 获取登录日志关键指标
export function userActiveLog(data) {
  return request({
    url: `${path}/log/UserActive/listMetrics`,
    method: 'get',
    params: data
  })
}

// 获取登录测试top10 用户
export function avtiveUserTop(data) {
  return request({
    url: `${path}/log/UserActive/avtiveUserTop`,
    method: 'get',
    params: data
  })
}

// 按域统计用户登录记录
export function loginDistribution(data) {
  return request({
    url: `${path}/log/UserActive/loginDistribution`,
    method: 'get',
    params: data
  })
}

// 模块访问频率top10
export function countByPanelTop10(data) {
  return request({
    url: `${path}/log/UserActive/countByPanelTop10`,
    method: 'get',
    params: data
  })
}

// 30天按域访问次数统计
export function loginDistributionLast30Days(data) {
  return request({
    url: `${path}/log/UserActive/loginDistributionLast30Days`,
    method: 'get',
    params: data
  })
}




// 增加用户是否接受报警提示
export function addUserAlertPermission(data) {
  return request({
    url: `${path}/userAlertPermission/add`,
    method: 'post',
    data
  })
}

// 更新用户是否接受报警提示
export function updateUserAlertPermission(data) {
  return request({
    url: `${path}/userAlertPermission/update`,
    method: 'post',
    data
  })
}

// 获取用户是否接受报警提示
export function getUserAlertPermission(id) {
  return request({
    url: `${path}/userAlertPermission/get/${id}`,
    method: 'get'
  })
}


// 文件上传
export function uploadFile(data) {
  return request({
    url: `${path}/system/file/uploadFile`,
    method: 'post',
    data
  })
}
// 获取图片
export function getImage(data) {
  return request({
    url: `${path}/system/file/getImage/${data}`,
    method: 'get'
  })
}

// 租户管理 ********************/
// 获取租户列表
export function tenantList(data) {
  return request({
    url: `${path}/user/tenant/list`,
    method: 'post',
    params: data
  })
}
// 新增租户
export function addTenant(data) {
  return request({
    url: `${path}/user/tenant/add`,
    method: 'post',
    data
  })
}
// 更新租户
export function updateTenant(data) {
  return request({
    url: `${path}/user/tenant/update`,
    method: 'post',
    data
  })
}
// 删除租户
export function deleteTenant(data) {
  return request({
    url: `${path}/user/tenant/delete`,
    method: 'post',
    params: data
  })
}
// ******************************/
// goodyear sso
export function goodyearSsoLogin() {
  return request({
    url: '/api/saml/ssoLogin',
    method: 'get'
  })
}


// 登录
export function login(data) {
  return request({
    url: '/oauth/token',
    method: 'post',
    params: data
  })
}
// 退出登录
export function logout(data) {
  return request({
    url: `${path}/user/user/logout`,
    method: 'post',
    data
  })
}
// 获取用户信息,通过userId
export function getUserInfo(data) {
  return request({
    url: `${path}/user/user/detail`,
    method: 'get',
    params: data
  })
}
// 获取用户列表,通过departmentId
export function getUserInfoByDptId(data) {
  return request({
    url: `${path}/user/user/listWithDepartInfo`,
    method: 'get',
    params: data
  })
}
// 获取部门树
export function GetDepartmentTree(data) {
  return request({
    url: `${path}/system/department/tree`,
    method: 'post',
    data
  })
}
// 获取部门详情
export function GetDepartmentDetail(data) {
  return request({
    url: `${path}/system/department/detail`,
    method: 'post',
    params: data
  })
}
// 添加部门
export function addDepartment(data) {
  return request({
    url: `${path}/system/department/add`,
    method: 'post',
    data
  })
}
// 编辑部门
export function editDepartment(data) {
  return request({
    url: `${path}/system/department/update`,
    method: 'post',
    data
  })
}
// 删除部门
export function deleteDepartment(data) {
  return request({
    url: `${path}/system/department/delete`,
    method: 'post',
    params: data
  })
}

// 获取业务日志
export function getBisLog(data, current, size) {
  return request({
    url: `${path}/system/log/page?current=${current}&size=${size}`,
    method: 'post',
    data
  })
}


// 获取日志
export function getLogList(data, current, size) {
  return request({
    url: `${path}/system/log/list?current=${current}&size=${size}`,
    method: 'post',
    data
  })
}
// 删除日志
export function deleteLog(data) {
  return request({
    url: `/system/log/delete`,
    method: 'get',
    params: data
  })
}
// 导出日志
export function exportLog(data) {
  return request({
    url: `/system/log/export`,
    method: 'get',
    params: data
  })
}
// 获取黑名单
export function getBlacklist(data) {
  return request({
    url: '/system/blacklist/list',
    method: 'get',
    params: data
  })
}
// 删除黑名单
export function deleteBlacklist(data) {
  return request({
    url: '/system/blacklist/delete',
    method: 'get',
    params: data
  })
}
// 增加黑名单
export function addBlacklist(data) {
  return request({
    url: '/system/blacklist/add',
    method: 'post',
    data
  })
}
// 编辑黑名单
export function editBlacklist(data) {
  return request({
    url: '/system/blacklist/update',
    method: 'post',
    data
  })
}
// 获取全部菜单
export function getAllMenus(data) {
  return request({
    url: `${path}/user/menu/tree`,
    method: 'get',
    data
  })
}

// 获取角色列表
export function getRoleList(data) {
  return request({
    url: `${path}/user/role/list`,
    method: 'post',
    params: data
  })
}

// 添加角色
export function addRole(data) {
  return request({
    url: `${path}/user/role/add`,
    method: 'post',
    data
  })
}
// 编辑角色
export function updateRole(data) {
  return request({
    url: `${path}/user/role/update`,
    method: 'post',
    data
  })
}
// 删除角色
export function deleteRole(data) {
  return request({
    url: `${path}/user/role/delete`,
    method: 'get',
    params: data
  })
}
// 根据角色id获取角色菜单
export function getMenusById(data) {
  return request({
    url: `${path}/user/role/menuinfos`,
    method: 'post',
    params: data
  })
}
// 获取全部用户
export function getAllUser(data) {
  return request({
    url: `${path}/user/user/all`,
    method: 'post',
    data
  })
}
// 添加用户
export function addUser(data) {
  return request({
    url: `${path}/user/user/add`,
    method: 'post',
    data
  })
}
// 更新用户
export function updateUser(data) {
  return request({
    url: `${path}/user/user/update`,
    method: 'post',
    data
  })
}
// 删除用户
export function deleteUser(data) {
  return request({
    url: `${path}/user/user/delete`,
    method: 'post',
    params: data
  })
}
// 重置密码
export function resetPassword(data) {
  return request({
    url: `${path}/user/user/resetpassword`,
    method: 'get',
    params: data
  })
}
// 冻结用户
export function disableUser(data) {
  return request({
    url: `${path}/user/user/disable`,
    method: 'get',
    params: data
  })
}
// 解冻用户
export function enableUser(data) {
  return request({
    url: `${path}/user/user/enable`,
    method: 'get',
    params: data
  })
}
// 获取字典表
export function getDictList(data) {
  return request({
    url: `${path}/system/dict/list`,
    method: 'post',
    params: data
  })
}
// 获取字典表所有类型
export function getDictTypeList(data) {
  return request({
    url: `${path}/system/dict/typelist`,
    method: 'post',
    data
  })
}
// 字典表类型搜索
export function getDictListByType(data) {
  return request({
    url: `${path}/system/dict/listByType`,
    method: 'get',
    params: data
  })
}
// 添加字典表
export function addDict(data) {
  return request({
    url: `${path}/system/dict/add`,
    method: 'post',
    data
  })
}
// 更新字典表
export function updateDict(data) {
  return request({
    url: `${path}/system/dict/update`,
    method: 'post',
    data
  })
}
// 删除字典表
export function deleteDict(data) {
  return request({
    url: `${path}/system/dict/delete`,
    method: 'post',
    params: data
  })
}
// 获取消息列表
export function getMsgList(data, current, size, keyword) {
  return request({
    url: `/system/message/list?current=${current}&size=${size}&keyword=${keyword}`,
    method: 'get',
    params: data
  })
}
// 删除消息
export function deleteMsg(data) {
  return request({
    url: '/system/message/delete',
    method: 'get',
    params: data
  })
}
// 发送消息
export function sendMsg(data) {
  return request({
    url: '/system/message/send',
    method: 'post',
    data
  })
}
// 获取流程列表
export function getProcessList(data) {
  return request({
    url: `/workflow/process/define/list`,
    method: 'post',
    params: data
  })
}
// 新建流程
export function createProcess(data) {
  return request({
    url: '/workflow/process/define/deploy',
    method: 'post',
    data
  })
}
// 详情流程
export function deleteProcess(data) {
  return request({
    url: '/workflow/process/define/delete',
    method: 'get',
    params: data
  })
}
// 详情流程
export function getProcessDetail(data) {
  return request({
    url: '/workflow/process/define/detail',
    method: 'get',
    params: data
  })
}
// 获取用户组列表
export function getUserGroup(data) {
  return request({
    url: `${path}/user/group/list`,
    method: 'get',
    params: data
  })
}
// 添加用户组
export function addUserGroup(data) {
  return request({
    url: `${path}/user/group/add`,
    method: 'post',
    data
  })
}
// 更新用户组
export function updateUserGroup(data) {
  return request({
    url: `${path}/user/group/update`,
    method: 'post',
    data
  })
}
// 删除用户组
export function deleteUserGroup(data) {
  return request({
    url: `${path}/user/group/delete`,
    method: 'get',
    params: data
  })
}
// 获取用户组下的用户
export function getUserFromGroup(data) {
  return request({
    url: `${path}/user/group/user/list`,
    method: 'get',
    params: data
  })
}
// 添加用户到指定用户组
export function addUserToGroup(data) {
  return request({
    url: `${path}/user/group/user/add`,
    method: 'get',
    params: data
  })
}
// 删除用户从指定用户组
export function deleteUserFromGroup(data) {
  return request({
    url: `${path}/user/group/user/delete`,
    method: 'get',
    params: data
  })
}
// 获取用户组下的设备
export function getDevFromGroup(data) {
  return request({
    url: `${path}/user/group/device/list`,
    method: 'get',
    params: data
  })
}
// 添加设备到指定用户组
export function addDevToGroup(data) {
  return request({
    url: '/system/usergroup/device/add',
    method: 'get',
    params: data
  })
}
// 删除设备从指定用户组
export function deleteDevFromGroup(data) {
  return request({
    url: '/system/usergroup/device/delete',
    method: 'get',
    params: data
  })
}

// 根据图片地址获取base64
export function iconBase64(data) {
  return request({
    url: `${path}/system/file/icon/base64`,
    method: 'get',
    params: data
  })
}

// 数据推送列表
export function dataPublishList() {
  return request({
    url: `${path}/system/unified/dataPublish/getAll`,
    method: 'get'
  })
}

// 用户修改密码
export function changePassword(params) {
  return request({
    url: `${path}/user/user/changePassword`,
    method: 'post',
    params: params
  })
}

