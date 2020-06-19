//数组提取某一项 返回新数组 
exports.install = function (Vue, options) {
  Vue.prototype.getAttrs = function (array, attr) {
    var arr = array.map((item) => {
      return item[attr];
    })
    return arr;
  };
};