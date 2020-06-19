const path = require("path");
module.exports = {
  publicPath: process.env.NODE_ENV === 'production' ? "./" : "/",
  lintOnSave: true,
  pages: {
    index: {
      entry: 'src/main.js',
      template: 'index.html',
      filename: 'index.html',
    },
  },
  chainWebpack: (config) => {
    const svgRule = config.module.rule('svg')
    svgRule.uses.clear()
    svgRule
      .use('svg-sprite-loader')
      .loader('svg-sprite-loader')
      .options({
        symbolId: 'icon-[name]'
      })
  },
  configureWebpack: (config) => {
    config.resolve = {
      alias: {
        'vue': 'vue/dist/vue.js',
        '@': path.resolve(__dirname, './src'),
        '@c': path.resolve(__dirname, './src/components'),
        '@main': path.resolve(__dirname, './src/views/main_container'),
      }
    }
  },
  css: {
    requireModuleExtension: true,
    loaderOptions: {
      sass: {
        prependData: `@import "@/styles/main.scss";`
      },
      scss: {
        prependData: `@import "@/styles/main.scss";`
      },
    },
  },
  devServer: {
    open: false,
    // // 跨域
    proxy: {
      '/devApi': {
        target: "http://www.web-jshtml.cn/productapi/token",
        changeOrigin: true,
        pathRewrite: {
          '^/devApi': ''
        }
      }
    },
  },

}