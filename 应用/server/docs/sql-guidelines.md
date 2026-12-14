# SQL 编写规范

> 本文件承载 V1.1 第 7 章「SQL 编写规范」的规范内容。
> AI 在生成任何 SQL/Mapper 代码时必须遵守。

---

## 字段选择

- **列表查询和分页查询禁止 `SELECT *`**，必须用 `select()` 指定所需字段；单条详情查询（如 `getById`）允许查询全部字段
- 查询列表时，只返回 VO 中定义的字段，不返回大字段（如 `TEXT`/`LONGTEXT`）除非显式需要
- MyBatis-Plus 使用 `select()` 指定查询列：

```java
// 正确
wrapper.select(EquipmentCameraEntity::getId, EquipmentCameraEntity::getName, EquipmentCameraEntity::getOnline);

// 禁止
wrapper.select(EquipmentCameraEntity.class, i -> true);
```

## 索引使用

- 高频率查询的 WHERE 条件字段应有索引覆盖（主键、唯一索引或普通索引）；低基数字段（如 `deleteStatus`）不强制建索引，但需避免单独以此字段过滤大表
- **禁止在 WHERE 中对索引字段使用函数或表达式**，否则索引失效：

```sql
-- 禁止
WHERE DATE(create_time) = '2024-01-01'
WHERE LEFT(name, 3) = 'ABC'
WHERE id + 1 = 100

-- 正确
WHERE create_time >= '2024-01-01 00:00:00' AND create_time < '2024-01-02 00:00:00'
WHERE name LIKE 'ABC%'
WHERE id = 99
```

- 多条件查询时，遵循最左前缀匹配原则，组合索引字段顺序与查询条件顺序一致
- 关联查询（JOIN）的关联字段必须有索引

## 批量操作

- 批量插入/更新每次不超过 **500 条**，分批提交：

```java
// 使用 MyBatis-Plus saveBatch
saveBatch(entityList, 500);

// 自定义 XML 批量插入，分批调用
List<List<XxxEntity>> partitions = Lists.partition(entityList, 500);
for (List<XxxEntity> batch : partitions) {
    xxxMapper.batchInsert(batch);
}
```

- 批量删除必须加 `LIMIT` 或分批执行，避免长事务锁表
- **禁止在业务高峰期执行全表更新/删除**

## 查询优化

- 统计类查询优先使用 `COUNT(主键)` 或 `COUNT(1)`，禁止 `COUNT(*)`
- 多表关联查询优先不超过 **3 张表**；超过 3 张表时需评估查询性能，必要时拆分为多次查询在 Service 层组装
- 分页查询**必须带排序条件**（如 `ORDER BY id DESC`），避免数据重复或遗漏：

```java
wrapper.orderByDesc(EquipmentCameraEntity::getId);
```

- 列表查询禁止返回全量数据，必须分页或限制返回条数（`LIMIT` / `Page`）
- 深分页优化：当 `pageNum > 100` 时，使用游标分页或 `WHERE id > lastId` 替代 `OFFSET` [建议]

## 事务与锁

- 事务中的 SQL 必须按索引顺序执行，避免死锁
- 在事务中进行批量更新时，先用 `SELECT ... FOR UPDATE` 锁定必要行：

```java
@Transactional(rollbackFor = Exception.class)
public void batchUpdate(List<Long> ids) {
    List<XxxEntity> lockedList = xxxMapper.selectBatchIds(ids);
    // 或自定义 XML: SELECT * FROM xxx WHERE id IN (...) FOR UPDATE
    lockedList.forEach(entity -> {
        entity.setStatus(newStatus);
    });
    updateBatchById(lockedList, 500);
}
```

- 事务尽量短小，**禁止在事务中调用外部接口或执行耗时操作**
- 例外：事务内的外部调用若为 fire-and-forget 模式（try-catch 独立处理、不影响事务回滚判定），允许但不推荐
- 只读查询使用 `@Transactional(readOnly = true)`，减少事务开销 [建议]

## 日志与监控

- Mapper 层使用 SLF4J 记录 SQL 执行时间，超过 **500ms** 的查询打印 `warn` 日志：

```java
long start = System.currentTimeMillis();
List<XxxEntity> result = xxxMapper.selectList(wrapper);
long cost = System.currentTimeMillis() - start;
if (cost > 500) {
    log.warn("慢查询, method=selectList, cost={}ms, params={}", cost, wrapper);
}
```

- 生产环境开启 MySQL 慢查询日志，阈值 1s [建议]
