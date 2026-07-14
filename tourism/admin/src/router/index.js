import Vue from 'vue'
import VueRouter from 'vue-router'
import store from '../store'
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
    ]
  }
]
// 后台部署在 /admin/ 子路径。hash 路由可避免刷新或从前台直达登录页时
// 由静态服务器返回 404，商家和管理员入口在开发/部署环境保持一致。
const router = new VueRouter({ mode: 'hash', base: '/admin/', routes })
router.beforeEach((to, from, next) => {
  if (to.meta.requiresAuth && !store.getters.isLogin) return next('/login')
  const account = store.getters.admin
  if (account?.role === 'merchant' && !['/merchant', '/profile', '/login'].includes(to.path)) {
    return next('/merchant')
  }
  if (account?.role === 'admin' && to.path === '/merchant') return next('/')
  next()
})
export default router
