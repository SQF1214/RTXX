import request from '@/utils/request'
const path = '/alarm'

/* 报警通知规则配置  */
// 获取通知规则列表
export function getNoticePage(data) {
  return request({
    url: `${path}/alarm/notice/configuration/page`,
    method: 'post',
    params: data
  })
}

// 添加通知规则
export function addNotice(data) {
  return request({
    url: `${path}/alarm/notice/configuration/add`,
    method: 'post',
    data
  })
}

// 更新通知规则
export function updateNotice(oldData, data) {
  return request({
    url: `${path}/alarm/notice/configuration/update?oldData=${encodeURIComponent(JSON.stringify(oldData))}`,
    method: 'post',
    data
  })
}

// 删除通知规则
export function delNotice(oldData, data) {
  return request({
    url: `${path}/alarm/notice/configuration/delete?oldData=${encodeURIComponent(JSON.stringify(oldData))}`,
    method: 'post',
    params: data
  })
}

// 获取通知规则详情
export function getNoticeDetailPage(data) {
  return request({
    url: `${path}/alarm/notice/configuration/details/page`,
    method: 'post',
    params: data
  })
}

// 添加通知规则详情
export function addNoticeDetail(data) {
  return request({
    url: `${path}/alarm/notice/configuration/details/add`,
    method: 'post',
    data
  })
}

// 更新通知规则详情
export function updateNoticeDetail(data) {
  return request({
    url: `${path}/alarm/notice/configuration/details/update`,
    method: 'post',
    data
  })
}

// 删除通知规则详情
export function delNoticeDetail(data) {
  return request({
    url: `${path}/alarm/notice/configuration/details/delete`,
    method: 'post',
    params: data
  })
}


// 获取配置列表
export function getPage(data) {
  const current = data.current
  const size = data.pageSize
  return request({
    url: `${path}/alarm/configuration/page?current=${current}&size=${size}&type=${data.type
      }&search=${data.search}`,
    method: 'post',
    data,
  })
}

// 添加报警配置
export function addConfiguration(data) {
  return request({
    url: `/alarm/alarm/configuration/add`,
    method: 'post',
    data,
  })
}
// 更新报警配置
export function updateConfiguration(oldData, data) {
  return request({
    url: `/alarm/alarm/configuration/update?oldData=${encodeURIComponent(JSON.stringify(oldData))}`,
    method: 'post',
    data,
  })
}
// 删除报警配置
export function deleteConfiguration(oldData, id) {
  return request({
    url: `/alarm/alarm/configuration/delete?alarmConId=${id}&oldData=${encodeURIComponent(JSON.stringify(oldData))}`,
    method: 'post',
  })
}

// 配置详情
export function detailConfiguration(id) {
  return request({
    url: `/alarm/alarm/configuration/detail?alarmConId=${id}`,
    method: 'post',
  })
}

// 根据子部件id获取传感器列表
export function getListBySubPartId(data) {
  return request({
    url: `/device/sensorConfiguration/listBySubPartId?subPartId=${data.subPartId}`,
    method: 'post',
    data,
  })
}

// 根据传感器ID获取采集点列表
export function getListBySensorId(data) {
  return request({
    url: `/device/dataPointConfiguration/listBySensorId?sensorId=${data.sensorId
      }`,
    method: 'post',
    data,
  })
}

