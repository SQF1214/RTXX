import request from '@/utils/request'


// 获取设备列表
export function getDeviceList(data) {
  const current = data.current
  const size = data.pageSize
  return request({
    url: `/device/equipmentConfiguration/list?current=${current}&size=${size}&search=${data.search}`,
    method: 'post',
    data,
  })
}


// 添加设备
export function addDevice(data) {
  return request({
    url: `/device/equipmentConfiguration/add`,
    method: 'post',
    data
  })
}
// 更新设备
export function updateDevice(oldData, data) {
  return request({
    url: `/device/equipmentConfiguration/update?oldData=${encodeURIComponent(JSON.stringify(oldData))}`,
    method: 'post',
    data
  })
}
// 删除设备
export function deleteDevice(oldData, id) {
  return request({
    url: `/device/equipmentConfiguration/delete/${id}?oldData=${encodeURIComponent(JSON.stringify(oldData))}`,
    method: 'get',
  })
}

// 下载设备导入模板
export function uploadDevice() {
  return request({
    url: `/device/equipmentConfiguration/downTemplate`,
    method: 'get',
  })
}


// 获取传感器
export function getSensorList(data) {
  const current = data.current
  const size = data.pageSize
  return request({
    url: `/device/sensorConfiguration/list?current=${current}&size=${size}&search=${data.search}`,
    method: 'post',
    data,
  })
}


// 添加传感器
export function addSensor(data) {
  return request({
    url: `/device/sensorConfiguration/add`,
    method: 'post',
    data
  })
}
// 更新传感器
export function updateSensor(oldData, data) {
  return request({
    url: `/device/sensorConfiguration/update?oldData=${encodeURIComponent(JSON.stringify(oldData))}`,
    method: 'post',
    data
  })
}
// 删除传感器
export function deleteSensor(oldData, id) {
  return request({
    url: `/device/sensorConfiguration/delete/${id}?oldData=${encodeURIComponent(JSON.stringify(oldData))}`,
    method: 'get',
  })
}

// 获取采集点
export function getdataPointList(data) {
  const current = data.current
  const size = data.pageSize
  return request({
    url: `/device/dataPointConfiguration/list?current=${current}&size=${size}&search=${data.search}`,
    method: 'post',
    data,
  })
}


// 添加采集点
export function adddataPoint(data) {
  return request({
    url: `/device/dataPointConfiguration/add`,
    method: 'post',
    data
  })
}
// 更新采集点
export function updatedataPoint(oldData, data) {
  return request({
    url: `/device/dataPointConfiguration/update?oldData=${encodeURIComponent(JSON.stringify(oldData))}`,
    method: 'post',
    data
  })
}
// 删除采集点
export function deletedataPoint(oldData, id) {
  return request({
    url: `/device/dataPointConfiguration/delete/${id}?oldData=${encodeURIComponent(JSON.stringify(oldData))}`,
    method: 'get',
  })
}

// 获取失效模式
export function getfailureModeList(data) {
  const current = data.current
  const size = data.pageSize
  return request({
    url: `/alarm/alarm/failure/mode/page?current=${current}&size=${size}&search=${data.search}&sensorType=${data.sensorType?data.sensorType:''}`,
    method: 'post'
  })
}


// 添加失效模式
export function addfailureMode(data) {
  return request({
    url: `/alarm/alarm/failure/mode/add`,
    method: 'post',
    data
  })
}
// 更新失效模式
export function updatefailureMode(oldData,data) {
  return request({
    url: `/alarm/alarm/failure/mode/update?oldData=${encodeURIComponent(JSON.stringify(oldData))}`,
    method: 'post',
    data
  })
}
// 删除失效模式
export function deletefailureMode(oldData, id) {
  return request({
    url: `/alarm/alarm/failure/mode/delete/${id}?oldData=${encodeURIComponent(JSON.stringify(oldData))}`,
    method: 'get',
  })
}

// 获取指导书手册
export function getguidanceList(data) {
  const current = data.current
  const size = data.pageSize
  // const fileName = data.fileName || ''
  return request({
    url: `/alarm/alarm/guidance/file/page?current=${current}&size=${size}&search=${data.search}&type=${data.type}`,
    method: 'get',
  })
}


// 添加指导书手册
export function addguidance(data) {
  return request({
    url: `/alarm/alarm/guidance/file/add`,
    method: 'post',
    data
  })
}
// 更新指导书手册
export function updateguidance(oldData, data) {
  return request({
    url: `/alarm/alarm/guidance/file/update?oldData=${encodeURIComponent(JSON.stringify(oldData))}`,
    method: 'post',
    data
  })
}
// 删除指导书手册
export function deleteguidance(oldData, id) {
  return request({
    url: `/alarm/alarm/guidance/file/delete/${id}?oldData=${encodeURIComponent(JSON.stringify(oldData))}`,
    method: 'get',
  })
}

// 获取指导书手册 根据自设备id 查询文件名列表
export function getguidanceFileList(data) {
  const current = data.current
  const size = data.pageSize
  const subPartId = data.subPartId
  return request({
    url: `/alarm/alarm/guidance/file/getFileName`,
    method: 'get',
    params: data
  })
}
