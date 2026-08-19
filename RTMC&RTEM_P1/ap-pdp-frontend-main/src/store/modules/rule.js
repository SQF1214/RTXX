
const state = {
  propertyList: []
}

const mutations = {
  SET_PROPERTY_LIST: (state, arr) => {
    state.propertyList = arr
  }
}

const actions = {
  // 设备属性数组
  setProperty({ commit }, arr) {
    commit('SET_PROPERTY_LIST', arr)
  }
}

export default {
  namespaced: true,
  state,
  mutations,
  actions
}

