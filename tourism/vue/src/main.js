import Vue from "vue";
import App from "./App.vue";
import router from "./router";
import store from "./store";
import ElementUI, { Message } from "element-ui";
import "element-ui/lib/theme-chalk/index.css";
import "./assets/styles/global.less";
import request from "./utils/request";

Vue.use(ElementUI);
Vue.prototype.$http = request;
const shortMessage = (options) =>
  Message({
    ...(typeof options === "string" ? { message: options } : options),
    duration:
      typeof options === "object" && options.duration != null
        ? options.duration
        : 1600,
  });
["success", "warning", "info", "error"].forEach((type) => {
  shortMessage[type] = (options) =>
    Message({
      ...(typeof options === "string" ? { message: options } : options),
      type,
      duration:
        typeof options === "object" && options.duration != null
          ? options.duration
          : 1600,
    });
});
shortMessage.closeAll = Message.closeAll;
Vue.prototype.$message = shortMessage;
Vue.config.productionTip = false;

new Vue({
  router,
  store,
  render: (h) => h(App),
}).$mount("#app");
