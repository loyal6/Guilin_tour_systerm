const { defineConfig } = require('@vue/cli-service')
module.exports = defineConfig({
  publicPath: '/admin/',
  transpileDependencies: true, lintOnSave: false,
  devServer: { port: 3001,
    historyApiFallback: { rewrites: [{ from: /^\/admin\/.*$/, to: '/admin/index.html' }] },
    proxy: {
      '/api':   { target: 'http://localhost:8082', changeOrigin: true },
      '/files': { target: 'http://localhost:8082', changeOrigin: true }
    }
  }
})
