const { defineConfig } = require('@vue/cli-service')

module.exports = defineConfig({
  transpileDependencies: true,
  lintOnSave: false,

  devServer: {
    host: '0.0.0.0',
    port: 3000,

    // 临时允许 cpolar 公网域名访问
    allowedHosts: 'all',

    historyApiFallback: true,

    proxy: {
      '/admin': {
        target: 'http://localhost:3001',
        changeOrigin: true,
        ws: true
      },
      '/api': {
        target: 'http://localhost:8082',
        changeOrigin: true
      },
      '/files': {
        target: 'http://localhost:8082',
        changeOrigin: true
      }
    }
  }
})
