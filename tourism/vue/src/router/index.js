import Vue from 'vue'
import VueRouter from 'vue-router'
import store from '../store'

Vue.use(VueRouter)

const routes = [
  { path: '/login',    name: 'Login',    component: () => import('../views/Login.vue') },
  {
    path: '/',
    component: () => import('../layouts/MainLayout.vue'),
    children: [
      { path: '',        name: 'Home',    component: () => import('../views/Home.vue') },
      { path: 'scenic',  name: 'Scenic',  component: () => import('../views/Scenic.vue') },
      { path: 'scenic/:id', name: 'ScenicDetail', component: () => import('../views/ScenicDetail.vue') },
      { path: 'guide',   name: 'Guide',   component: () => import('../views/Guide.vue') },
      { path: 'guide/:id', name: 'GuideDetail', component: () => import('../views/GuideDetail.vue') },
      { path: 'hotel',   name: 'Hotel',   component: () => import('../views/Hotel.vue') },
      { path: 'hotel/:id', name: 'HotelDetail', component: () => import('../views/HotelDetail.vue') },
      { path: 'ticket',  name: 'Ticket',  component: () => import('../views/Ticket.vue') },
      { path: 'trip-room', name: 'TripCollaboration', component: () => import('../views/TripCollaboration.vue') },
      { path: 'route-prototype', name: 'TripPrototype', component: () => import('../views/TripPrototype.vue') },
      { path: 'route',   name: 'Route',   component: () => import('../views/RoutePlan.vue') },
      { path: 'faq',     name: 'Faq',     component: () => import('../views/Faq.vue') },
      { path: 'route-plan', redirect: '/route' },
      {
        path: 'profile',
        component: () => import('../views/profile/ProfileLayout.vue'),
        meta: { requiresAuth: true },
        children: [
          { path: '',        component: () => import('../views/profile/MyInfo.vue') },
          { path: 'guides',  component: () => import('../views/profile/MyGuides.vue') },
          { path: 'favorites', component: () => import('../views/profile/MyFavorites.vue') },
          { path: 'orders',  component: () => import('../views/profile/MyOrders.vue') }
          ,{ path: 'trips', component: () => import('../views/profile/MyTrips.vue') }
          ,{ path: 'schedules', component: () => import('../views/profile/MySchedules.vue') }
          ,{ path: 'reviews', component: () => import('../views/profile/MyReviews.vue') }
        ]
      }
    ]
  }
]

// hash 模式让路线规划、登录和个人中心在直接打开/刷新时都由前端接管，
// 不依赖本地静态服务器额外配置 history fallback。
const router = new VueRouter({ mode: 'hash', base: '/', routes })

router.beforeEach((to, from, next) => {
  if (to.meta.requiresAuth && !store.getters.isLogin) {
    next('/login')
  } else {
    next()
  }
})

export default router
