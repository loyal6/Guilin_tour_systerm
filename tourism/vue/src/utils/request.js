import axios from 'axios'
import { Message } from 'element-ui'
import store from '../store'
import router from '../router'

const service = axios.create({
  baseURL: '/api',
  timeout: 60000
})

service.interceptors.request.use(config => {
  const token = localStorage.getItem('token')
  if (token) config.headers['Authorization'] = 'Bearer ' + token
  return config
})

service.interceptors.response.use(
  res => {
    const data = res.data
    if (data.code === 200) return data
    if (data.code === 401) {
      store.commit('LOGOUT')
      if (router.currentRoute.path !== '/login') {
        router.replace('/login').catch(() => {})
      }
      return Promise.reject(new Error('未登录'))
    }
    Message.error(data.message || '请求失败')
    return Promise.reject(new Error(data.message))
  },
  err => {
    Message.error(err.message || '网络错误')
    return Promise.reject(err)
  }
)

export default service
