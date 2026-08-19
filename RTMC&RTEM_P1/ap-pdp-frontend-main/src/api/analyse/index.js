import request from '@/utils/request'

// 分析卡片管理
// 获取分析卡片
export function getAnalyseList(current, size, data) {
  return request({
    url: `/alarm/alarm/dataAnalysis/analyzeCard/page?current=${current}&size=${size}`,
    method: 'post',
    data: data
  })
}

// 新增或修改分析卡片
export function addOrUpdateAnalyse(data) {
  return request({
    url: `/alarm/alarm/dataAnalysis/analyzeCard/add`,
    method: 'post',
    data,
  })
}
// 删除分析卡片
export function delAnalyse(id) {
  return request({
    url: `/alarm/alarm/dataAnalysis/analyzeCard/delete/${id}`,
    method: 'get',
  })
}

// 保存收藏
export function saveFavorite(data) {
  return request({
    url: `/device/favoriteUser/saveBatch`,
    method: 'post',
    data,
  })
}

// 获取收藏
export function getFavoriteList(data) {
  return request({
    url: `/device/favoriteUser/all`,
    method: 'post',
    data: data,
  })
}

// 新增收藏
export function addFavorite(data) {
  return request({
    url: `/device/favoriteUser/add`,
    method: 'post',
    data: data,
  })
}

// 更新收藏
export function updateFavorite(data) {
  return request({
    url: `/device/favoriteUser/update`,
    method: 'post',
    data: data,
  })
}

// sku下拉项
export function getSkuList(data) {
  return request({
    url: `/device/sku-analysis/list`,
    method: 'post',
    data: data,
  })
}

// 表格柱状图折线图
export function getDeadload(data) {
  return request({
    url: `/device/sku-analysis/deadload-analysis`,
    method: 'post',
    data: data,
  })
}

// 获取sku每锅能耗
export function getSkuAnalysis(data) {
  return request({
    url: `/device/sku-energy-analysis/data`,
    method: 'post',
    data,
  })
}

// 导出SKU每锅能耗
export function exportSkuAnalysis(data) {
  return request({
    url: `/device/export/sku-energy-analysis/data`,
    method: 'post',
    data,
  })
}

// 获取sku周期能耗统计
export function getSkuAnalysisByTime(data) {
  return request({
    url: `/device/sku-energy-analysis/time`,
    method: 'post',
    data,
  })
}

// 能耗分析
export function getEnergyAnalysis(data) {
  return request({
    url: `/device/electricity-analysis/time`,
    method: 'post',
    data,
  })
}

// 周期电力能耗锅平均分析
export function getElecPerBacth(data) {
  return request({
    url: `/device/batch-num-energy-analysis/electricity`,
    method: 'post',
    data,
  })
}

// 周期CA能耗锅平均分析
export function getCaPerBacth(data) {
  return request({
    url: `/device/batch-num-energy-analysis/ca`,
    method: 'post',
    data,
  })
}

// 周期CA&Steam能耗锅平均分析
export function getEnergyPerBacth(data) {
  return request({
    url: `/device/batch-num-energy-analysis/energy-per-batch`,
    method: 'post',
    data,
  })
}

// 根据sku获取sku平均能耗
export function getSkuAvg(sku) {
  return request({
    url: `/device/skuAvg/${sku}`,
    method: 'get',
  })
}

// 按时间查询分类RETME分类报警数量
export function getAlarmCount(data) {
  return request({
    url: `/alarm/alarm/gty/logAnalysis/alarmCount`,
    method: 'get',
    params: data,
  })
}

// 按时间查询sku能耗报警数量
export function getSkuEnergyCount(data) {
  return request({
    url: `/alarm/alarm/gty/logAnalysis/skuEnergyCount`,
    method: 'get',
    params: data,
  })
}

// 查询sku能耗列表
export function getSkuEnergyList(data) {
  return request({
    url: `/alarm/alarm/gty/logAnalysis/skuList`,
    method: 'get',
    params: data,
  })
}

// 分页多条件查询快照列表
export function faultSnapshot(data) {
  return request({
    url: `/device/faultSnapshot/list`,
    method: 'post',
    data: data,
  })
}

// 分页多条件查询故障快照列表
export function faultSnapshotDetails(data) {
  return request({
    url: `/device/faultSnapshotDetails/list`,
    method: 'post',
    data: data,
  })
}

// 新增故障快照及详情，并将状态设置为“待同步”
export function faultSnapshotAdd(data) {
  return request({
    url: `/device/faultSnapshot/add`,
    method: 'post',
    data: data,
  })
}

// 获取ES数据(折线图)
export function esDataById(data) {
  return request({
    url: `/device/faultSnapshot/getDataById`,
    method: 'post',
    data: data,
  })
}

// 同步故障快照数据到ES
export function faultSnapshotSync(id) {
  return request({
    url: `/device/faultSnapshot/sync/${id}`,
    method: 'post',
    // data: data,
  })
}

// 根据主表ID查询新索引的数据
export function queryFaultDetailDataById(snapshotId) {
  return request({
    url: `/device/faultSnapshot/queryFaultDetailData/${snapshotId}`,
    method: 'get',
  })
}

// 根据ID查询故障快照
export function queryFaultDetailByid(id) {
  return request({
    url: `/device/faultSnapshot/get/${id}`,
    method: 'get',
  })
}

// 导出多个CSV文件并打包成ZIP
export function exportMultipleCsv(id) {
  return request({
    url: `/device/faultSnapshot/exportMultipleCsv/${id}`,
    method: 'get',
  })
}

// 更新字表数据
export function updateSnapshot(data) {
  return request({
    url: `/device/faultSnapshot/updateSnapshot`,
    method: 'post',
    data: data,
  })
}

// 删除快照字表数据
export function faultSnapshotDetailsDel(id) {
  return request({
    url: `/device/faultSnapshotDetails/delete/${id}`,
    method: 'post',
  })
}

// 删除快照数据
export function faultSnapshotDel(id) {
  return request({
    url: `/device/faultSnapshot/delete/${id}`,
    method: 'post',
  })
}

// 获取小停机明细
export function pageSmallDown(data) {
  return request({
    url: `/device/Extruders/pageSmallDown`,
    method: 'post',
    params: data,
  })
}
