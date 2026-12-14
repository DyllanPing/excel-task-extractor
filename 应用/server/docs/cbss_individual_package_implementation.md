# CBSS单独包支持实现方案

## 1. 需求说明

保持现有套包逻辑不变，支持CBSS下单时根据`service_id`配置创建不同类型的资源包：
- **套包模式（默认）**：如果`cbss_service_resource_mapping`表中没有配置该`service_id`，则拆分成云存包+算法包+推送包
- **单独包模式**：如果`cbss_service_resource_mapping`表中配置了该`service_id`对应的`resource_type`，则只创建对应类型的资源包

## 2. 数据库修改

### 2.1 cbss_service_info表添加type字段（可选）

```sql
ALTER TABLE cbss_service_info 
ADD COLUMN type VARCHAR(20) DEFAULT 'bundle' COMMENT '服务类型：cloud-云存包，algorithm-算法包，cascade-推送包，bundle-套包（仅用于记录，不影响业务逻辑）';
```

### 2.2 新增cbss_service_resource_mapping表（核心配置表）

```sql
CREATE TABLE cbss_service_resource_mapping (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键，自增',
    user_id_cbss VARCHAR(50) COMMENT 'CBSS用户ID',
    service_id VARCHAR(50) COMMENT '服务ID',
    resource_id BIGINT COMMENT '资源包ID',
    resource_type VARCHAR(20) COMMENT '资源包类型：cloud-云存包，algorithm-算法包，cascade-推送包',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_user_id_cbss (user_id_cbss),
    INDEX idx_service_id (service_id),
    INDEX idx_resource_id (resource_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='CBSS服务资源包映射关系表';
```

## 3. 业务逻辑

### 3.1 判断逻辑

在处理CBSS订单时，系统会：
1. 根据请求中的`service_id`查询`cbss_service_resource_mapping`表
2. 如果查询到配置记录，则根据配置的`resource_type`创建对应类型的资源包
3. 如果没有查询到配置记录，则使用默认的套包逻辑（拆分成云存包+算法包+推送包）

### 3.2 配置示例

#### 配置单独云存包
```sql
INSERT INTO cbss_service_resource_mapping (service_id, resource_type) 
VALUES ('11008465', 'cloud');
```
**效果**：service_id为'11008465'的订单只创建云存包

#### 配置单独算法包
```sql
INSERT INTO cbss_service_resource_mapping (service_id, resource_type) 
VALUES ('11008466', 'algorithm');
```
**效果**：service_id为'11008466'的订单只创建算法包

#### 配置单独推送包
```sql
INSERT INTO cbss_service_resource_mapping (service_id, resource_type) 
VALUES ('11008467', 'cascade');
```
**效果**：service_id为'11008467'的订单只创建推送包

#### 配置组合包（云存+算法）
```sql
INSERT INTO cbss_service_resource_mapping (service_id, resource_type) 
VALUES ('11008468', 'cloud'), ('11008468', 'algorithm');
```
**效果**：service_id为'11008468'的订单创建云存包和算法包

## 4. 代码修改

### 4.1 新增文件

1. **CbssServiceResourceMappingEntity.java** - 映射关系实体类
2. **CbssServiceResourceMappingMapper.java** - Mapper接口
3. **CbssServiceResourceMappingService.java** - Service接口
4. **CbssServiceResourceMappingServiceImpl.java** - Service实现类

### 4.2 修改文件

1. **CbssServiceInfoPO.java** - 添加type字段（可选）
2. **CbssServiceInfoDTO.java** - 添加type字段（可选）
3. **CbssServiceInfoServiceImpl.java** - 添加type字段转换（可选）
4. **CbssOrderInfoServiceImpl.java** - 核心修改：
   - 注入`CbssServiceResourceMappingService`
   - 修改`resourceTrans`方法，添加查询映射表的逻辑
   - 新增`resourceTransBundle`方法，提取套包逻辑

### 4.3 核心代码逻辑

```java
private List<ResourcePackageEntity> resourceTrans(CbssServiceInfoDTO cbssServiceInfoDTO, String userIdCbss, UserEntity userEntity){
    List<ResourcePackageEntity> result = new ArrayList<>();
    
    // 查询cbss_service_resource_mapping表，判断是否配置了单独包
    List<Integer> resourceTypes = cbssServiceResourceMappingService.getResourceTypesByServiceId(cbssServiceInfoDTO.getServiceId());
    
    // 如果没有配置，使用套包逻辑
    if (resourceTypes == null || resourceTypes.isEmpty()) {
        return resourceTransBundle(cbssServiceInfoDTO, userIdCbss, userEntity);
    }
    
    // 根据配置的资源包类型创建对应的资源包
    for (Integer resourceType : resourceTypes) {
        // 创建对应类型的资源包
        // resourceType: 1-云存包, 2-算法包, 3-推送包
    }
    
    return result;
}
```

## 5. 使用示例

### 5.1 套包下单（默认行为）

**请求示例**：
```json
{
  "body": {
    "servList": [
      {
        "serviceId": "11008461",
        "attrList": [
          {"attrCode": "aispDaytype74", "attrValue": "1"},
          {"attrCode": "aispUsetype74", "attrValue": "1"}
        ]
      }
    ]
  }
}
```

**数据库配置**：`cbss_service_resource_mapping`表中没有`service_id='11008461'`的记录

**结果**：创建1个云存包 + 5个算法包（场景1）

### 5.2 单独云存包下单

**请求示例**：
```json
{
  "body": {
    "servList": [
      {
        "serviceId": "11008465",
        "attrList": [
          {"attrCode": "aispDaytype74", "attrValue": "1"},
          {"attrCode": "aispUsetype74", "attrValue": "1"}
        ]
      }
    ]
  }
}
```

**数据库配置**：
```sql
INSERT INTO cbss_service_resource_mapping (service_id, resource_type) VALUES ('11008465', 'cloud');
```

**结果**：只创建1个云存包

### 5.3 单独算法包下单

**请求示例**：
```json
{
  "body": {
    "servList": [
      {
        "serviceId": "11008466",
        "attrList": [
          {"attrCode": "aispDaytype74", "attrValue": "1"}
        ]
      }
    ]
  }
}
```

**数据库配置**：
```sql
INSERT INTO cbss_service_resource_mapping (service_id, resource_type) VALUES ('11008466', 'algorithm');
```

**结果**：只创建1个算法包

## 6. 向后兼容性

- **现有数据**：`cbss_service_info`表的`type`字段默认值为'bundle'，现有数据自动识别为套包
- **现有接口**：请求格式不变，无需修改前端或上游系统
- **现有流程**：所有现有的订单处理、场景更新、资源到期等流程不受影响
- **默认行为**：如果`cbss_service_resource_mapping`表中没有配置，则使用套包逻辑

## 7. 配置管理

### 7.1 添加配置

```sql
-- 配置单独云存包
INSERT INTO cbss_service_resource_mapping (service_id, resource_type) VALUES ('11008465', 'cloud');

-- 配置单独算法包
INSERT INTO cbss_service_resource_mapping (service_id, resource_type) VALUES ('11008466', 'algorithm');

-- 配置单独推送包
INSERT INTO cbss_service_resource_mapping (service_id, resource_type) VALUES ('11008467', 'cascade');
```

### 7.2 删除配置

```sql
-- 删除配置，恢复套包逻辑
DELETE FROM cbss_service_resource_mapping WHERE service_id = '11008465';
```

### 7.3 查询配置

```sql
-- 查询某个service_id的配置
SELECT * FROM cbss_service_resource_mapping WHERE service_id = '11008465';

-- 查询所有单独包配置
SELECT DISTINCT service_id, resource_type FROM cbss_service_resource_mapping;
```

## 8. 测试建议

### 8.1 单元测试

- 测试`cbss_service_resource_mapping`表为空时，使用套包逻辑
- 测试`cbss_service_resource_mapping`表有配置时，创建对应类型的资源包
- 测试配置多个资源类型时，创建多个资源包
- 测试不支持的资源类型时，抛出异常

### 8.2 集成测试

- 测试套包下单流程（无配置）
- 测试单独云存包下单流程（有配置）
- 测试单独算法包下单流程（有配置）
- 测试单独推送包下单流程（有配置）
- 测试组合包下单流程（配置多个类型）
- 测试订单变更、取消、撤回等流程

### 8.3 兼容性测试

- 测试现有订单数据是否正常处理
- 测试现有接口是否正常工作
- 测试添加/删除配置后的行为变化

## 9. 注意事项

1. **配置优先级**：`cbss_service_resource_mapping`表的配置优先级高于默认套包逻辑
2. **配置管理**：建议通过后台管理界面管理配置，避免直接操作数据库
3. **数据迁移**：上线前需要确认哪些`service_id`需要配置为单独包
4. **监控告警**：建议添加监控，当创建资源包失败时及时告警
