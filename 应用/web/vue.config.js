const fs = require("fs");
const path = require("path");
const CompressionPlugin = require("compression-webpack-plugin");
const WebpackObfuscator = require("webpack-obfuscator");

/**
 * 处理路径
 * @param dir 路径
 * @returns {string} 返回处理之后的路径
 */
function resolve(dir) {
  return path.join(__dirname, dir);
}

// 图片压缩依赖的原生优化器，由各包 postinstall 从 GitHub 下载，网络不通时会缺失并导致编译失败
const IMAGE_OPTIMIZER_BINS = [
  "pngquant-bin/vendor/pngquant.exe",
  "gifsicle/vendor/gifsicle.exe",
  "mozjpeg/vendor/cjpeg.exe",
  "optipng-bin/vendor/optipng.exe",
  "cwebp-bin/vendor/cwebp.exe",
];

const hasImageOptimizers = IMAGE_OPTIMIZER_BINS.every((bin) =>
  fs.existsSync(path.join(__dirname, "node_modules", bin))
);

// 本地开发（vue-cli-service serve）不启用图片压缩，避免依赖原生优化器
const isDevServer = process.argv.includes("serve");

module.exports = {
  // 静态资源公共路径：部署在 nginx 子路径（如 /aisight/）时需与部署路径一致，默认根路径
  publicPath: process.env.VUE_APP_PUBLIC_PATH || "/",
  // 代理
  devServer: {
    host: "0.0.0.0",
    port: 9009,
    open: true,
    proxy: {
      [process.env.VUE_APP_BASE_API]: {
        target: process.env.VUE_APP_API,
        changeOrigin: true,
        pathRewrite: {
          ["^" + process.env.VUE_APP_BASE_API]: "",
        },
        // 添加 onProxyReq 钩子，打印转发的请求信息
        onProxyReq: (proxyReq, req) => {
          // 最终请求的完整 URL = target + 重写后的路径
          const target = process.env.VUE_APP_API;
          // 重写后的路径：原始路径去掉 base 前缀
          const rewrittenPath = req.url.replace(new RegExp("^" + process.env.VUE_APP_BASE_API), "");
          const fullUrl = target + rewrittenPath;
          const redact = (url) => url.replace(/([?&]token=)[^&#]*/gi, "$1<redacted>");
          console.log(`[Proxy] ${req.method} ${redact(req.url)} -> ${redact(fullUrl)}`);
        },
      },
    },
  },
  configureWebpack: () => {
    const isProd = process.env.NODE_ENV === "production";
    const re = {
      name: process.env.VUE_APP_TITLE,
      resolve: {
        alias: {
          "@": resolve("src"),
        },
      },
      devtool: false,
      optimization: {
        splitChunks: {
          chunks: "all",
          cacheGroups: {
            elementUI: {
              name: "chunk-element-ui",
              test: /[\\/]node_modules[\\/]element-ui[\\/]/,
              priority: 20,
              chunks: "all",
            },
            echarts: {
              name: "chunk-echarts",
              test: /[\\/]node_modules[\\/]echarts[\\/]/,
              priority: 20,
              chunks: "all",
            },
            vendors: {
              name: "chunk-vendors",
              test: /[\\/]node_modules[\\/]/,
              priority: 10,
              chunks: "initial",
            },
          },
        },
      },
      plugins: [
        new CompressionPlugin({
          // 不启用文件缓存
          cache: false,
          // 压缩文件格式
          test: /\.(js|css|html|png|jpe?g|gif|svg|woff2?|eot|ttf|otf)$/i,
          // 压缩后的文件名
          filename: "[path].gz[query]",
          // 使用gzip压缩
          algorithm: "gzip",
          // 压缩率小于1才会压缩
          minRatio: 0.8,
        }),
      ],
    };
    // 生产环境加密
    if (isProd) {
      re.plugins.unshift(
        // 代码加密（排除 node_modules，避免 vendors 体积膨胀数倍）
        new WebpackObfuscator(
          {
            rotateUnicodeArray: true,
            reservedStrings: [" "],
          },
          ["**/node_modules/**"]
        )
      );
    }
    return re;
  },
  chainWebpack: (config) => {
    config.module.rule("svg").exclude.add(resolve("src/assets/svg")).end();
    config.module
      .rule("svg-sprite-loader")
      .test(/\.svg$/)
      .include.add(resolve("src/assets/svg"))
      .end()
      .use("svg-sprite-loader")
      .loader("svg-sprite-loader")
      .options({
        symbolId: "icon-[name]",
      })
      .end();

    // 配置图片压缩：本地 serve 不启用；构建时仅在原生优化器齐备的情况下启用
    if (!isDevServer) {
      if (hasImageOptimizers) {
        config.module
          .rule("images")
          .test(/\.(png|jpe?g|gif|webp)(\?.*)?$/)
          .use("image-webpack-loader")
          .loader("image-webpack-loader")
          .options({
            mozjpeg: { progressive: true, quality: 65 },
            optipng: { enabled: false },
            pngquant: { quality: [0.65, 0.9], speed: 4 },
            gifsicle: { interlaced: false },
            webp: { quality: 75 },
          })
          .end();
      } else {
        console.warn(
          "[vue.config] 未找到图片压缩所需的原生优化器，已跳过 image-webpack-loader（产物图片未压缩）"
        );
      }
    }

    // 配置字体压缩
    config.module
      .rule("fonts")
      .test(/\.(ttf)(\?.*)?$/i)
      .use("file-loader")
      .loader("file-loader")
      .end();

    // 修复字体压缩后element ui图标未正常显示问题
    config.module
      .rule("element-fonts")
      .test(/\.(woff2?|eot|otf)(\?.*)?$/i)
      .use("url-loader")
      .loader("url-loader")
      .options({
        limit: 4096,
        name: "fonts/[name].[hash:7].[ext]",
      })
      .end();
  },
};
