const { defineConfig } = require('@vue/cli-service')
const apiTarget = process.env.VUE_APP_API_TARGET || 'http://localhost:8082'
module.exports = defineConfig({
  publicPath: '/admin/',
  transpileDependencies: true, lintOnSave: false,
  devServer: { port: 3001,
    historyApiFallback: { rewrites: [{ from: /^\/admin\/.*$/, to: '/admin/index.html' }] },
    proxy: {
      '/api':   { target: apiTarget, changeOrigin: true },
      '/files': { target: apiTarget, changeOrigin: true }
    }
  }
})
