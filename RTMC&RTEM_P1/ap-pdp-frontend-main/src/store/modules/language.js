import Cookies from 'js-cookie'

const state = {
  lan: 'zh'
}

const mutations = {
  SET_LAN: (state, lan) => {
    state.lan = lan
    Cookies.set('language', lan)
  }
}

const actions = {
  // 语言切换
  changeLanguage({ commit }, lan) {
    commit('SET_LAN', lan)
  }
}

export default {
  namespaced: true,
  state,
  mutations,
  actions
}

