<template>
  <div class="login-page">
    <div class="brand-panel">
      <div class="brand-mark">桂</div>
      <p class="eyebrow">GUILIN SMART JOURNEY</p>
      <h1>从一张地图，<br />走进桂林山水。</h1>
      <p class="lead">
        AI 路线规划、真实景点、沿途天气与行程收藏，都在一次旅程里。
      </p>
      <el-button class="plan-now" round @click="$router.push('/route')"
        >先规划路线，再决定出发 <i class="el-icon-right"
      /></el-button>
    </div>
    <div class="auth-panel">
      <div class="auth-card">
        <p class="eyebrow green">WELCOME BACK</p>
        <h2>{{ roleMeta.title }}</h2>
        <p class="muted">{{ roleMeta.tip }}</p>
        <div class="role-switch">
          <button
            v-for="item in roles"
            :key="item.value"
            :class="{ active: role === item.value }"
            @click="role = item.value"
          >
            <i :class="item.icon" /> {{ item.label }}
          </button>
        </div>
        <el-form
          :model="form"
          ref="loginForm"
          :rules="rules"
          @submit.native.prevent="handleLogin"
        >
          <el-form-item prop="username"
            ><el-input
              v-model="form.username"
              prefix-icon="el-icon-user"
              :placeholder="loginType === 'email' ? '注册邮箱' : '用户名'"
          /></el-form-item>
          <el-form-item prop="password"
            ><el-input
              v-model="form.password"
              prefix-icon="el-icon-lock"
              type="password"
              placeholder="密码"
              show-password
          /></el-form-item>
          <div class="form-row">
            <el-radio-group v-model="loginType" size="mini"
              ><el-radio-button label="account">账号</el-radio-button
              ><el-radio-button label="email"
                >邮箱</el-radio-button
              ></el-radio-group
            >
          </div>
          <el-button
            type="primary"
            native-type="submit"
            class="submit"
            :loading="loading"
            >进入{{ roleMeta.title }}</el-button
          >
        </el-form>
        <div class="register-link" v-if="role !== 'admin'">
          还没有账号？<el-link type="primary" @click="openRegister"
            >邮箱验证注册</el-link
          >
        </div>
        <div class="register-link" v-else>
          <el-link @click="goAdmin">前往独立管理后台</el-link>
        </div>
      </div>
    </div>

    <el-dialog
      :title="role === 'merchant' ? '商家入驻' : '用户注册'"
      :visible.sync="showRegister"
      width="460px"
      center
    >
      <el-form
        :model="regForm"
        ref="regForm"
        :rules="regRules"
        label-position="top"
      >
        <el-form-item label="用户名" prop="username"
          ><el-input v-model="regForm.username"
        /></el-form-item>
        <el-form-item label="密码" prop="password"
          ><el-input
            v-model="regForm.password"
            type="password"
            show-password
            placeholder="至少8位，建议包含字母与数字"
        /></el-form-item>
        <el-form-item :label="role === 'merchant' ? '商家名称' : '昵称'"
          ><el-input v-model="regForm.nickname"
        /></el-form-item>
        <el-form-item label="邮箱" prop="email"
          ><el-input v-model="regForm.email"
        /></el-form-item>
        <el-form-item label="邮箱验证码" prop="emailCode"
          ><div class="code-row">
            <el-input v-model="regForm.emailCode" maxlength="6" /><el-button
              :disabled="countdown > 0"
              :loading="codeLoading"
              @click="sendCode"
              >{{
                countdown > 0 ? countdown + "s 后重发" : "发送验证码"
              }}</el-button
            >
          </div></el-form-item
        >
      </el-form>
      <span slot="footer"
        ><el-button @click="showRegister = false">取消</el-button
        ><el-button type="primary" :loading="regLoading" @click="handleRegister"
          >验证并注册</el-button
        ></span
      >
    </el-dialog>
  </div>
</template>

<script>
export default {
  data() {
    return {
      roles: [
        { value: "user", label: "用户", icon: "el-icon-user" },
        { value: "merchant", label: "商家", icon: "el-icon-s-shop" },
        { value: "admin", label: "管理员", icon: "el-icon-setting" },
      ],
      role: "user",
      loginType: "account",
      loading: false,
      showRegister: false,
      regLoading: false,
      codeLoading: false,
      countdown: 0,
      timer: null,
      form: { username: "", password: "" },
      regForm: {
        username: "",
        password: "",
        nickname: "",
        email: "",
        emailCode: "",
      },
      rules: {
        username: [{ required: true, message: "请输入账号", trigger: "blur" }],
        password: [{ required: true, message: "请输入密码", trigger: "blur" }],
      },
      regRules: {
        username: [{ required: true, message: "请输入用户名" }],
        password: [{ required: true, min: 8, message: "密码至少8位" }],
        email: [{ required: true, type: "email", message: "请输入有效邮箱" }],
        emailCode: [{ required: true, len: 6, message: "请输入6位验证码" }],
      },
    };
  },
  computed: {
    roleMeta() {
      return {
        user: { title: "用户登录", tip: "发现景点并保存你的专属路线" },
        merchant: { title: "商家入口", tip: "管理住宿、门票与旅行服务" },
        admin: { title: "管理员入口", tip: "进入平台运营与内容管理" },
      }[this.role];
    },
  },
  beforeDestroy() {
    clearInterval(this.timer);
  },
  methods: {
    openRegister() {
      this.showRegister = true;
    },
    goAdmin() {
      window.location.href = "http://localhost:3001/admin/#/login?role=admin";
    },
    async sendCode() {
      await this.$refs.regForm.validateField("email", async (err) => {
        if (err) return;
        this.codeLoading = true;
        try {
          await this.$http.post("/auth/email-code", {
            email: this.regForm.email,
          });
          this.$message.success("验证码已发送");
          this.countdown = 60;
          this.timer = setInterval(() => {
            if (--this.countdown <= 0) clearInterval(this.timer);
          }, 1000);
        } finally {
          this.codeLoading = false;
        }
      });
    },
    async handleLogin() {
      await this.$refs.loginForm.validate();
      if (this.role === "merchant") {
        window.location.href = "http://localhost:3001/admin/#/login?role=merchant";
        return;
      }
      if (this.role === "admin") {
        this.goAdmin();
        return;
      }
      this.loading = true;
      try {
        const res = await this.$http.post("/auth/login", {
          ...this.form,
          loginType: this.loginType,
          role: this.role,
        });
        this.$store.commit("SET_USER", {
          user: res.data.user,
          token: res.data.token,
        });
        this.$message.success("登录成功");
        this.$router.push(this.$route.query.redirect || "/");
      } finally {
        this.loading = false;
      }
    },
    async handleRegister() {
      await this.$refs.regForm.validate();
      this.regLoading = true;
      try {
        await this.$http.post("/auth/register", {
          ...this.regForm,
          role: this.role,
        });
        this.$message.success("注册成功，请登录");
        this.showRegister = false;
        this.form.username = this.regForm.username;
      } finally {
        this.regLoading = false;
      }
    },
  },
};
</script>

<style lang="less" scoped>
.login-page {
  min-height: 100vh;
  display: grid;
  grid-template-columns: 1.08fr 0.92fr;
  background: #f7f4ed;
  color: #173d35;
}
.brand-panel {
  padding: 9vh 9vw;
  display: flex;
  flex-direction: column;
  justify-content: center;
  background: linear-gradient(
      120deg,
      rgba(5, 38, 33, 0.9),
      rgba(11, 78, 65, 0.45)
    ),
    url("~@/assets/lijiang.jpg") center/cover;
}
.brand-mark {
  width: 64px;
  height: 64px;
  border: 1px solid rgba(255, 255, 255, 0.6);
  border-radius: 50%;
  display: grid;
  place-items: center;
  color: #fff;
  font: 32px serif;
}
.eyebrow {
  letter-spacing: 3px;
  font-size: 12px;
  color: #d7c28d;
  margin: 28px 0 12px;
}
.brand-panel h1 {
  font: 600 54px/1.25 "Microsoft YaHei";
  color: #fff;
  margin: 0;
}
.lead {
  color: rgba(255, 255, 255, 0.78);
  font-size: 16px;
  line-height: 1.8;
  max-width: 520px;
}
.plan-now {
  margin-top: 34px;
  width: max-content;
  background: #e4c886;
  border: 0;
  color: #173d35;
  font-weight: 700;
}
.auth-panel {
  display: grid;
  place-items: center;
  padding: 48px;
}
.auth-card {
  width: 100%;
  max-width: 430px;
}
.green {
  color: #287a68;
  margin-top: 0;
}
.auth-card h2 {
  font-size: 32px;
  margin: 0 0 8px;
}
.muted {
  color: #83908c;
  margin-bottom: 24px;
}
.role-switch {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 8px;
  margin-bottom: 24px;
}
.role-switch button {
  border: 1px solid #d9dfdc;
  background: #fff;
  padding: 12px 6px;
  border-radius: 10px;
  color: #6a7672;
  cursor: pointer;
}
.role-switch button.active {
  background: #174f43;
  color: #fff;
  border-color: #174f43;
  box-shadow: 0 8px 20px rgba(23, 79, 67, 0.18);
}
.form-row {
  display: flex;
  justify-content: flex-end;
  margin: -4px 0 16px;
}
.submit {
  width: 100%;
  height: 44px;
  background: #174f43;
  border-color: #174f43;
}
.register-link {
  text-align: center;
  margin-top: 20px;
  color: #8a948f;
}
.code-row {
  display: flex;
  gap: 8px;
}
.code-row .el-input {
  flex: 1;
}
@media (max-width: 850px) {
  .login-page {
    grid-template-columns: 1fr;
  }
  .brand-panel {
    min-height: 38vh;
    padding: 48px 28px;
  }
  .brand-panel h1 {
    font-size: 38px;
  }
  .auth-panel {
    padding: 38px 24px;
  }
}
</style>
