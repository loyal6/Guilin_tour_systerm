import Vue from 'vue'
import Vuex from 'vuex'
Vue.use(Vuex)

export default new Vuex.Store({
  state: {
    user: JSON.parse(localStorage.getItem('user') || 'null'),
    token: localStorage.getItem('token') || '',
    locale: localStorage.getItem('locale') === 'en' ? 'en' : 'zh'
  },
  mutations: {
    SET_USER(state, { user, token }) {
      state.user = user
      state.token = token
      localStorage.setItem('user', JSON.stringify(user))
      localStorage.setItem('token', token)
    },
    LOGOUT(state) {
      state.user = null
      state.token = ''
      localStorage.removeItem('user')
      localStorage.removeItem('token')
    },
    SET_LOCALE(state, locale) {
      state.locale = locale === 'en' ? 'en' : 'zh'
      localStorage.setItem('locale', state.locale)
    }
  },
  getters: {
    isLogin: state => !!state.token,
    userInfo: state => state.user,
    locale: state => state.locale
  }
})
