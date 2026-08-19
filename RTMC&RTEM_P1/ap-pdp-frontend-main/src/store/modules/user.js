
import { login, logout, getUserInfo } from '@/api/system'
import { getToken, setToken, removeToken, setTokenHead, setRefreshToken, removeRefreshToken } from '@/utils/auth'
import { resetRouter } from '@/router'

const getDefaultState = () => {
  return {
    userId: '',
    token: getToken(),
    name: '',
    avatar: '',
    leftNavState: '',
    roles: [],
    flag: '',
    baseIp: '',
    permissions: [],
    roleList: []
  }
}

const state = getDefaultState()

const mutations = {
  RESET_STATE: (state) => {
    Object.assign(state, getDefaultState())
  },
  SET_TOKEN: (state, token) => {
    state.token = token
  },
  SET_NAME: (state, name) => {
    state.name = name
  },
  SET_USERID: (state, id) => {
    state.userId = id
  },
  SET_AVATAR: (state, avatar) => {
    state.avatar = avatar
  },
  SET_ROLES: (state, roles) => {
    state.roles = roles
  },
  SET_ROLE_LIST: (state, roleList) => {
    state.roleList = roleList
  },
  SET_FLAG: (state, flag) => {
    state.flag = flag
  },
  SET_IP: (state, ip) => {
    state.baseIp = ip
  },
  SET_PERMISSIONS: (state, permissions) => {
    state.permissions = permissions
  }
}

const actions = {
  // 用户密码登录
  login({ commit }, userInfo) {
    const { username, password } = userInfo
    return new Promise((resolve, reject) => {
      login({
        username: username.trim(),
        password: password,
        grant_type: 'password',
        client_id: '1',
        client_secret: 'e10adc3949ba59abbe56e057f20f883e'
      }).then(response => {
        const { data } = response
        // 设置token，暂以userId替代----
        commit('SET_TOKEN', data.token)
        setToken(data.token)
        setTokenHead(data.tokenHead)
        setRefreshToken(data.refreshToken)
        resolve()
      }).catch(error => {
        reject(new Error(error))
      })
    })
  },

  loginBySSO({ commit }, token, refereshToken) {
    return new Promise((resolve) => {
      commit('SET_TOKEN', token)
      setToken(token)
      setRefreshToken(refereshToken)
      setTokenHead("Bearer ")
      resolve()
    })
  },

  // refresh_token 刷新token
  loginByRefresh({ commit }, refresh_token) {
    return new Promise((resolve, reject) => {
      login({
        refresh_token: refresh_token,
        grant_type: 'refresh_token',
        client_id: '1',
        client_secret: 'e10adc3949ba59abbe56e057f20f883e'
      }).then(response => {
        const { data } = response
        // 设置token，暂以userId替代----
        commit('SET_TOKEN', data.token)
        setToken(data.token)
        setTokenHead(data.tokenHead)
        setRefreshToken(data.refreshToken)
        resolve()
      }).catch(error => {
        reject(new Error(error))
      })
    })
  },

  // 获取用户信息
  getInfo({ commit, state }) {
    return new Promise((resolve, reject) => {
      getUserInfo().then(response => {
        let data
        if (response?.data) {
          data = response.data
        }

        if (!data) {
          reject(new Error('获取用户信息失败'))
        }
        const { roleList, username, ip, userId, permissions } = data
        commit('SET_USERID', userId)
        commit('SET_PERMISSIONS', permissions)
        commit('SET_ROLE_LIST', roleList)
        commit('SET_ROLES', roleList[0].name)
        commit('SET_NAME', username)
        commit('SET_IP', ip)
        resolve(data)
      }).catch(error => {
        reject(new Error(error))
      })
    })
  },

  // 退出登录
  logout({ commit, state }) {
    return new Promise((resolve, reject) => {
      logout().then(() => {
        removeToken() // 必须先清除token
        removeRefreshToken()
        resetRouter()
        commit('RESET_STATE')
        commit('SET_PERMISSIONS', [])
        resolve()
      }).catch(error => {
        reject(new Error(error))
      })
    })
  },

  // 清除 token
  removeToken({ commit }) {
    return new Promise(resolve => {
      removeToken() // 必须先清除token
      removeRefreshToken()
      localStorage.removeItem('userId')
      localStorage.removeItem('userName')
      commit('RESET_STATE')
      resolve()
    })
  }
}

export default {
  namespaced: true,
  state,
  mutations,
  actions
}

