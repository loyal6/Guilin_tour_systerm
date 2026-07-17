import Vue from 'vue'
import VueRouter from 'vue-router'
import store from '../store'
import axios from 'axios'
Vue.use(VueRouter)
const routes = [
  { path: '/login', component: () => import('../views/Login.vue') },
  {
    path: '/', component: () => import('../layouts/AdminLayout.vue'),
    meta: { requiresAuth: true },
    children: [
      { path: '',          component: () => import('../views/Dashboard.vue') },
      { path: 'analytics', component: () => import('../views/Analytics.vue') },
      { path: 'merchant',  component: () => import('../views/Merchant.vue') },
      { path: 'users',     component: () => import('../views/Users.vue') },
      { path: 'profile',   component: () => import('../views/Profile.vue') },
      { path: 'scenic',    component: () => import('../views/Scenic.vue') },
      { path: 'category',  component: () => import('../views/Category.vue') },
      { path: 'comments',  component: () => import('../views/Comments.vue') },
      { path: 'guides',    component: () => import('../views/Guides.vue') },
      { path: 'favorites', component: () => import('../views/Favorites.vue') },
      { path: 'tickets',   component: () => import('../views/Tickets.vue') },
      { path: 'orders',    component: () => import('../views/Orders.vue') },
      { path: 'hotels',    component: () => import('../views/Hotels.vue') },
      { path: 'banners',   component: () => import('../views/Banners.vue') },
      { path: 'security',  component: () => import('../views/Security.vue') },
    ]
  }
]
// 后台部署在 /admin/ 子路径。hash 路由可避免刷新或从前台直达登录页时
// 由静态服务器返回 404，商家和管理员入口在开发/部署环境保持一致。
const router = new VueRouter({ mode: 'hash', base: '/admin/', routes })
let validatedToken = ''
router.beforeEach(async (to, from, next) => {
  if (!to.matched.some(record => record.meta.requiresAuth)) return next()
  const token = localStorage.getItem('admin_token')
  if (!token) return next('/login')
  if (validatedToken !== token) {
    try {
      const response = await axios.get('/api/user/me', {
        headers: { Authorization: 'Bearer ' + token },
        timeout: 10000
      })
      const account = response.data && response.data.data
      if (response.data.code !== 200 || !account || !['admin', 'merchant'].includes(account.role)) {
        throw new Error('invalid admin session')
      }
      store.commit('SET_ADMIN', { user: account, token })
      validatedToken = token
    } catch (error) {
      validatedToken = ''
      store.commit('LOGOUT')
      return next('/login')
    }
  }
  const account = store.getters.admin
  if (account?.role === 'merchant' && !['/merchant', '/profile', '/login'].includes(to.path)) {
    return next('/merchant')
  }
  if (account?.role === 'admin' && to.path === '/merchant') return next('/')
  next()
})
export default router
