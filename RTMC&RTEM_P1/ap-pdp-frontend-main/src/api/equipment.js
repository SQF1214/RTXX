import request from '@/utils/request'

export function calculation(data) {
  return request({
    url: '/device/Extruders/calculation',
    method: 'get',
    params: data,
  })
}


// 查询挤出机今日状态
export function getWorkStatus(data) {
  return request({
    url: '/device/Extruders/getWorkStatus',
    method: 'post',
    data: data,
  })
}

// 查询日周月echarts
export function countSensorByType(data) {
  return request({
    url: '/device/sensorConfiguration/countSensorByType',
    method: 'post',
    params: data,
  })
}

// 查询传感器设备图
export function listSensorAlarm(data) {
  return request({
    url: '/device/sensorConfiguration/listSensorAlarm',
    method: 'post',
    params: data,
  })
}

// 按周期查询各传感器报警次数
export function getAlertBySensorType(data) {
  return request({
    url: '/device/sensorConfiguration/getSensorAlarmByType?cycle=' + data.cycle,
    method: 'get',
  })
}

// 能耗数据查询
export function getEnergyData(data) {
  return request({
    url: '/device/energyConsumption/getEnergyData',
    method: 'post',
    params: data,
  })
}

// 停机模式维护
export function getAlarmControl(data) {
  return request({
    url: '/alarm/alarm/configuration/getAlarmControl',
    method: 'get',
    params: data
  })
}

// 更新停机模式
export function updateAlarmControl(data) {
  return request({
    url: '/alarm/alarm/configuration/updateAlarmControl',
    method: 'post',
    data
  })
}