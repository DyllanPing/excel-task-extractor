# 远程巡店空摄像头门店

接口：`GET /store/pageInspectionCameras`。

## 修复行为

查询以企业内有效门店为主，保留没有可见摄像头的门店。设备逻辑删除、注销/停用/注册中状态、门店绑定和设备授权条件都在左连接中判断，避免再次过滤空门店。

- 有可见摄像头：继续每个摄像头一行。
- 无可见摄像头：返回一行门店数据，`storeId`、`storeName`正常返回；`equipmentId`、`equipmentName`、`online`为null，`itemCount`为0。
- 企业、门店筛选和门店员工的当前门店限制保持有效；不返回无权查看的摄像头。
- 分页继续按门店ID、摄像头ID稳定排序；空门店行也占一条分页记录，`total`包含空门店行，不代表摄像头总数。

示例记录：

```json
{
  "storeId": "21",
  "storeName": "示例门店",
  "equipmentId": null,
  "equipmentName": null,
  "online": null,
  "itemCount": 0
}
```

## App展示

按`storeId`分组时保留空门店行，仅将`equipmentId`非null的记录加入摄像头数组。空门店显示门店名称、`0个摄像头`，摄像头区域显示`该门店暂未关联摄像头`；不渲染可点击的空摄像头卡片。

`itemCount`仍表示摄像头关联的有效点检项数量，不是门店摄像头数量。分页可能拆开同一门店的摄像头，当前页条数不能当作该门店完整摄像头总数。

本次修改后端接口；App页面文案与展示需在App代码中联调确认。
