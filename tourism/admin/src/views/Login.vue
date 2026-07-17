<template>
  <div class="admin-login">
    <div class="login-box">
      <div style="text-align:center;margin-bottom:28px">
        <img src="https://api.dicebear.com/7.x/bottts/svg?seed=admin" style="width:60px;border-radius:50%"/>
        <h2 style="margin-top:12px;color:#2c3e50">桂林旅游管理系统</h2>
        <p style="color:#999;font-size:13px;letter-spacing:1px">GUILIN TOURISM ADMIN</p>
      </div>
      <el-form :model="form" ref="form" :rules="rules" @submit.native.prevent="login">
        <el-form-item><el-radio-group v-model="role"><el-radio-button label="admin">管理员</el-radio-button><el-radio-button label="merchant">商家</el-radio-button></el-radio-group></el-form-item>
        <el-form-item prop="username">
          <el-input v-model="form.username" prefix-icon="el-icon-user" placeholder="管理员账号"/>
        </el-form-item>
        <el-form-item prop="password">
          <el-input v-model="form.password" prefix-icon="el-icon-lock" type="password" show-password placeholder="密码"/>
        </el-form-item>
        <el-button type="primary" native-type="submit" style="width:100%;margin-top:4px" :loading="loading">登 录</el-button>
      </el-form>
    </div>
  </div>
</template>
<script>
export default {
  data() { return {
    loading: false, role: 'admin',
    form: { username: '', password: '' },
    rules: {
      username: [{ required: true, message: '请输入账号' }],
      password: [{ required: true, message: '请输入密码' }]
    }
  }},
  created() { if (this.$route.query.role === 'merchant') { this.role='merchant'; this.form={username:'',password:''} } },
  methods: {
    async login() {
      await this.$refs.form.validate()
      this.loading = true
      try {
        const res = await this.$http.post('/auth/login', { ...this.form, loginType: 'account', role: this.role })
        if (res.data.user.role !== this.role) { this.$message.error('账号角色与入口不匹配'); return }
        this.$store.commit('SET_ADMIN', { user: res.data.user, token: res.data.token })
        this.$router.push(this.role === 'merchant' ? '/merchant' : '/')
      } finally { this.loading = false }
    }
  }
}
</script>
<style lang="less" scoped>
.admin-login {
  min-height: 100vh; display: flex; align-items: center; justify-content: center;
  background: linear-gradient(135deg,#1a6b3c 0%,#2d9cdb 100%);
}
.login-box {
  background: #fff; border-radius: 16px; padding: 40px; width: 380px;
  box-shadow: 0 20px 60px rgba(0,0,0,.2);
}
</style>
