import request from '@/utils/request'
const path = '/alarm'

// 获取音频文件列表
export function getAlertAudio(data) {
  return request({
    url: `${path}/alarm/alarmAudio/page`,
    method: 'post',
    data
  })
}

// 新增音频文件
export function addAlertAudio(data) {
  return request({
    url: `${path}/alarm/alarmAudio/add`,
    method: 'post',
    data
  })
}

// 修改音频文件
export function updateAlertAudio(data) {
  return request({
    url: `${path}/alarm/alarmAudio/update`,
    method: 'post',
    data
  })
}

// 删除音频文件
export function delAlertAudio(id) {
  return request({
    url: `${path}/alarm/alarmAudio/delete/${id}`,
    method: 'get'
  })
}

// 获取激活音频文件
export function getActiveAlertAudio() {
  return request({
    url: `${path}/alarm/alarmAudio/viewFile`,
    method: 'get'
  })
}