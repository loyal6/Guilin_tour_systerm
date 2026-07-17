import axios from 'axios'
import { Message } from 'element-ui'
import router from '../router'
const service = axios.create({ baseURL: '/api', timeout: 60000 })
service.interceptors.request.use(config => {
  const token = localStorage.getItem('admin_token')
  if (token) config.headers['Authorization'] = 'Bearer ' + token
  return config
})
service.interceptors.response.use(
  res => {
    if (res.data.code === 200) return res.data
    if (res.data.code === 401) {
      localStorage.removeItem('admin_user')
      localStorage.removeItem('admin_token')
      if (router.currentRoute.path !== '/login') router.replace('/login')
    }
    Message.error(res.data.message || '请求失败')
    return Promise.reject(new Error(res.data.message))
  },
  err => {
    if (err.response && err.response.status === 401) {
      localStorage.removeItem('admin_user')
      localStorage.removeItem('admin_token')
      if (router.currentRoute.path !== '/login') router.replace('/login')
      Message.error('登录状态已失效，请重新登录')
    } else {
      Message.error(err.message || '网络错误')
    }
    return Promise.reject(err)
  }
)
export default service
