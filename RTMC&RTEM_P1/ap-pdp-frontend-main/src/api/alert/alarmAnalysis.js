import request from "@/utils/request";
const path = "/alarm";

// 设备停机分析
export function listMetrics(data) {
  return request({
    url: `${path}/alarm/dataAnalysis/listMetrics`,
    method: "get",
    params: data,
  });
}

// 报警分布
export function alarmDistribution(data) {
  return request({
    url: `${path}/alarm/dataAnalysis/alarmDistribution`,
    method: "get",
    params: data,
  });
}

// 报警分布-通过故障模式和部件类型统计
export function getAlarmByEname(data) {
  return request({
    url: `${path}/alarm/dataAnalysis/getAlarmByEname`,
    method: "get",
    params: data,
  });
}

// 报警故障趋势分析
export function getAlarmTrend(data) {
  return request({
    url: `${path}/alarm/dataAnalysis/getAlarmTrend`,
    method: "get",
    params: data,
  });
}

// 报警处置分析
export function getAlarmHandCount(data) {
  return request({
    url: `${path}/alarm/dataAnalysis/getAlarmHandCount`,
    method: "get",
    params: data,
  });
}

// MTTR
export function mttrAnalyse(data) {
  return request({
    url: `${path}/alarm/dataAnalysis/getRecoveryCountByTeam`,
    method: "get",
    params: data,
  });
}

