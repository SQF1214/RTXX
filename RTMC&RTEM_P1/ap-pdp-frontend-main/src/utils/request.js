import axios from 'axios'
import { Message } from 'element-ui'
import store from '@/store'
import { getToken, getTokenHead, getRefreshToken } from '@/utils/auth'
const showMessage = Symbol('showMessage')

// 重写
class DonMessage {
  success(options, single = true) {
    this[showMessage]('success', options, single)
  }
  warning(options, single = true) {
    this[showMessage]('warning', options, single)
  }
  info(options, single = true) {
    this[showMessage]('info', options, single)
  }
  error(options, single = true) {
    this[showMessage]('error', options, single)
  }

  [showMessage](type, options, single) {
    if (single) {
      // 判断是否已存在Message
      if (document.getElementsByClassName('el-message').length === 0) {
        Message[type](options)
      }
    } else {
      Message[type](options)
    }
  }
}
// 使用这个
const MessageOnce = new DonMessage()

// 创建axios实例
const service = axios.create({
  baseURL: process.env.VUE_APP_BASE_API // url = base url + request url
  // withCredentials: true, // send cookies when cross-domain requests
  // timeout: 5000 // 设置请求超时时间
})

// 请求拦截器
service.interceptors.request.use(
  config => {
    if (store.getters.token) {
      config.headers['Authorization'] = (getTokenHead() + getToken()) || ''
    }
    return config
  },
  error => {
    return Promise.reject(new Error(error))
  }
)

// 响应拦截器
service.interceptors.response.use(
  /**
   * 如果您想获取诸如标题或状态之类的http信息
   * 请返回 return  response => response
  */

  /**
   * 通过自定义代码确定请求状态
   * 也可以通过自定义代码确定请求状态
   */
  response => {
    const res = response.data
    if (res.code == '200' || res.code == '0000') {
      return res
    } else {
      MessageOnce.error({
        message: res.msg || res.message || 'Error',
        type: 'error',
        duration: 2 * 1000
      })
      return Promise.reject(new Error(res.msg || res.message || 'Error'))
    }
  },
  async error => {
    // 未登录; 清除token,跳转登录页
    if (error?.response?.status == '401') {
      const refreshToken = getRefreshToken()
      if (refreshToken) {
        try {
          // 假设有刷新token的action
          await store.dispatch('user/loginByRefresh', refreshToken)
          // 重新发起原请求
          error.config.headers['Authorization'] = getTokenHead() + getToken()
          return service(error.config)
        } catch (e) {
          await store.dispatch('user/removeToken')
          MessageOnce.error({
            message: '登录已过期，请重新登录',
            type: 'error',
            duration: 2 * 1000
          })
          setTimeout(() => {
            location.reload()
          }, 1000)
          // return Promise.reject(e)
        }
      } else {
        await store.dispatch('user/removeToken')
        MessageOnce.error({
          message: '未登录或token已过期',
          type: 'error',
          duration: 2 * 1000
        })
        setTimeout(() => {
          location.reload()
        }, 1000)
        // return Promise.reject(error)
      }
      // return Promise.reject('未登录或token已过期')
    } else {
      // return Promise.reject(error)
    }
  }
)

export default service
