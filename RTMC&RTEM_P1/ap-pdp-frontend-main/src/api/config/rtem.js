import request from '@/utils/request'

// 获取PM列表
export function pmSettingPage(data) {
  const current = data.current
  const size = data.size
  return request({
    url: `/device/pmSetting/page?current=${current}&size=${size}`,
    method: 'post',
    data
  })
}

// 更新PM
export function pmSettingAdd(data) {
  return request({
    url: `/device/pmSetting/add`,
    method: 'post',
    data
  })
}

// 删除PM
export function pmSettingDel(data) {
  return request({
    url: `/device/pmSetting/delete/${data.id}`,
    method: 'get'
  })
}


// 能耗预计值设置
// 获取能耗预计值设置列表
export function energyConsumptionPage(data) {
  return request({
    url: `/device/energyConsumption/page?current=1&size=10`,
    method: 'post'
  })
}

// 获取能耗预计值设置列表
export function energyConsumptionAdd(data) {
  return request({
    url: `/device/energyConsumption/add`,
    method: 'post',
    data
  })
}


