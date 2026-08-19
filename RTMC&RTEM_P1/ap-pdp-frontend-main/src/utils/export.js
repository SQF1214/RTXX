import axios from 'axios'
import { getToken, getTokenHead } from '@/utils/auth'
export function exportExecl(data, url, fileName, method, params) {
  axios({
    method: method || 'post',
    responseType: 'blob',
    url: process.env.VUE_APP_BASE_API + url,
    data: data,
    params: params,
    headers: {
      Authorization: (getTokenHead() + getToken()) || ''
    }
  }).then((res) => {
    if (res.status === 200) {
      const blob = new Blob([res.data], {
        type: 'application/vnd.ms-excel'
      })
      const url = window.URL.createObjectURL(blob)
      const link = document.createElement('a')
      link.style.display = 'none'
      link.href = url
      link.download = fileName
      document.body.appendChild(link)
      link.click()
      document.body.removeChild(link)
    } else {
      this.$message.error('导出失败')
    }
  })
}

export function exportZip(data, url, fileName, method, params) {
  axios({
    method: method || 'post',
    responseType: 'blob',
    url: process.env.VUE_APP_BASE_API + url,
    data: data,
    params: params,
    headers: {
      Authorization: (getTokenHead() + getToken()) || ''
    }
  }).then((res) => {
    if (res.status === 200) {
      // 创建CSV内容
      const blob = new Blob([res.data], { type: 'application/zip' });
      const url = window.URL.createObjectURL(blob)
      const link = document.createElement('a')
      link.style.display = 'none'
      link.href = url
      link.download = fileName
      document.body.appendChild(link)
      link.click()
      document.body.removeChild(link)
    } else {
      this.$message.error('导出失败')
    }
  })
}

// 通用导出
export function baseExport(data, url, fileName) {
  axios({
    method: 'get',
    responseType: 'blob',
    url: process.env.VUE_APP_BASE_API + url,
    data: data,
    headers: {
      Authorization: (getTokenHead() + getToken()) || ''
    }
  }).then(res => {
    if (res.status === 200) {
      const blob = new Blob([res.data])
      if ('download' in document.createElement('a')) {
        // 非IE下载
        const elink = document.createElement('a')
        elink.download = fileName // 命名下载名称
        elink.style.display = 'none'
        elink.href = URL.createObjectURL(blob) // 表示一个指定的file对象或Blob对象
        document.body.appendChild(elink)
        elink.click() // 点击触发下载
        URL.revokeObjectURL(elink.href) // 释放URL 对象
        document.body.removeChild(elink)
      } else {
        // IE10+下载
        navigator.msSaveBlob(blob, fileName)
      }
    } else {
      this.$message.error('导出失败')
    }
  })
}
