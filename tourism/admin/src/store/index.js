import Vue from 'vue'
import Vuex from 'vuex'
Vue.use(Vuex)
export default new Vuex.Store({
  state: {
    admin: JSON.parse(localStorage.getItem('admin_user') || 'null'),
    token: localStorage.getItem('admin_token') || ''
  },
  mutations: {
    SET_ADMIN(state, { user, token }) {
      state.admin = user; state.token = token
      localStorage.setItem('admin_user', JSON.stringify(user))
      localStorage.setItem('admin_token', token)
    },
    LOGOUT(state) {
      state.admin = null; state.token = ''
      localStorage.removeItem('admin_user'); localStorage.removeItem('admin_token')
    }
  },
  getters: { isLogin: s => !!s.token, admin: s => s.admin }
})
