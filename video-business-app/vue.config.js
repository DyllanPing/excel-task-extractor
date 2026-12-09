// 引入fs依赖
const fs = require("fs");
// 引入配置
const uniConfig = require("./src/config");

module.exports = {
  // 避免app运行不能使用部分组件
  transpileDependencies: ["@dcloudio/uni-ui", "uview-ui"],
  // 关闭项目中Uncaught runtime errors
  devServer: {
    client: {
      overlay: false,
    },
  },
};

// 通过rewriteManifest函数修改manifest.json
rewriteManifest([
  // 修改name
  {
    name: "name",
    value: `${uniConfig.title}`,
  },
  {
    name: "h5.title",
    value: `${uniConfig.title}`,
  },
  {
    name: "versionName",
    value: `${uniConfig.versionName}`,
  },
  {
    name: "versionCode",
    value: `${uniConfig.versionCode}`,
  },
]);

/**
 * @author likj36
 * @time 2023/9/4
 * @description 编译之前修改manifest.json
 * @param config 参数 eg:  [{name: 'app-plus.usingComponents', value: false}]
 */

function rewriteManifest(config) {
  // manifest.json位置
  const manifestPath = "./src/manifest.json";
  // 先读manifest.json
  let Manifest = fs.readFileSync(manifestPath, { encoding: "utf-8" });
  // 定义替换函数
  function replaceManifest(path, value) {
    const arr = path.split(".");
    const len = arr.length;
    const lastItem = arr[len - 1];
    let i = 0;
    let ManifestArr = Manifest.split(/\n/);
    for (let index = 0; index < ManifestArr.length; index++) {
      const item = ManifestArr[index];
      if (new RegExp(`"${arr[i]}"`).test(item)) ++i;
      if (i === len) {
        const hasComma = /,/.test(item);
        ManifestArr[index] = item.replace(
          new RegExp(`"${lastItem}"[\\s\\S]*:[\\s\\S]*`),
          `"${lastItem}" : "${value}"${hasComma ? "," : ""}`
        );
        break;
      }
    }
    Manifest = ManifestArr.join("\n");
  }
  if (Array.isArray(config)) {
    for (const item of config) {
      replaceManifest(item.name, item.value);
    }
  }
  // 最后重新写入
  fs.writeFileSync(manifestPath, Manifest, {
    flag: "w",
  });
}
