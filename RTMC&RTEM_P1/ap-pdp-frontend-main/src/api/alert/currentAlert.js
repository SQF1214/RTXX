import request from '@/utils/request'
const path = '/device'
const path2 = '/alarm'

// 获取分类统计
export function getCount(data) {
  // const current = data.current
  // const size = data.pageSize
  return request({
    url: `${path2}/alarm/gty/count`,
    method: 'post',
    data: data
  })
}

// 获取查询条件
export function getCondition(data) {
  return request({
    url: `${path}/equipmentConfiguration/alarm/condition`,
    method: 'post',
    data
  })
}

// 获取报警列表
export function getAlarmList(data) {
  const current = data.current
  const size = data.pageSize
  return request({
    url: `${path2}/alarm/gty/page?current=${current}&size=${size}`,
    method: 'post',
    data
  })
}

// 根据报警ID获取报警详情
export function getAlertById(data) {
  return request({
    url: `/alarm/alarm/gty/getById`,
    method: 'post',
    params: data
  })
}

// 产品详情
export function detailProd(data) {
  return request({
    url: `${path2}/alarm/gty/detail`,
    method: 'post',
    params: data
  })
}

// 获取es时序数据
export function queryDeviceMetrics(index, data) {
  return request({
    url: `${path}/dev/rpcEs/select?index=${index}`,
    method: 'post',
    data
  })
}

// 获取处置建议
export function getSuggestion(data) {
  return request({
    url: `${path2}/alarm/failure/mode/suggestion`,
    method: 'get',
    params: data
  })
}

// 告警明细 查询
export function getDetail(data) {
  const alarmLogId = data.alarmLogId
  return request({
    url: `/alarm/alarm/gty/detail?alarmLogId=${alarmLogId}`,
    method: 'post',
    data,
  })
}

// 告警明细 新增
export function addDetail(data) {
  return request({
    url: `/alarm/alarm/gty/detail/add`,
    method: 'post',
    data,
  })
}

// 强制关闭告警
export function cancelAlarm(data) {
  return request({
    url: `/alarm/alarm/gty/detail/cancelAlarm`,
    method: 'post',
    data,
  })
}

// 告警明细 修改
export function updateDetail(data) {
  return request({
    url: `/alarm/alarm/gty/detail/update`,
    method: 'post',
    data,
  })
}

// 中断报警
export function isInterrupted(data) {
  return request({
    url: `/alarm/alarm/gty/isInterrupted`,
    method: 'get'
  })
}

// 根据起止时间获取SKU 锅炉能耗数据
export function getSkuData(data) {
  return request({
    url: `/device/dev/rpcEs/sku`,
    method: 'post',
    data,
  })
}