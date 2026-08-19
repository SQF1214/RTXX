import axios from 'axios'
import { getToken, getTokenHead } from '@/utils/auth'

// 导出Excel公用方法
export function exportMethod(data) {
  axios({
    method: data.method,
    url: `${data.url}${data.params ? '?' + data.params : ''}`,
    responseType: 'blob',
    data: data.data,
    headers: {
      'Authorization': (getTokenHead() + getToken()) || ''
    }
  }).then((res) => {
    const blob = res.data

    const link = document.createElement('a')
    const blobData = new Blob([blob], { type: 'application/vnd.ms-excel' })
    link.style.display = 'none'
    link.href = URL.createObjectURL(blobData)

    // link.download = res.headers['content-disposition'] //下载后文件名
    link.download = data.fileName // 下载的文件名
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
  }).catch(error => {
    this.$Notice.error({
      title: '错误',
      desc: '网络连接错误'
    })
    console.log(error)
  })
}
