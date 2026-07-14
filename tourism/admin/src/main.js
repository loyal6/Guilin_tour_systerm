import Vue from 'vue'
import App from './App.vue'
import router from './router'
import store from './store'
import ElementUI from 'element-ui'
import 'element-ui/lib/theme-chalk/index.css'
import request from './utils/request'
import './assets/admin.less'
Vue.use(ElementUI)
Vue.prototype.$http = request
Vue.config.productionTip = false
new Vue({ router, store, render: h => h(App) }).$mount('#app')
