-- =============================================================
-- 资源包 used_count 存量对账与订正脚本
-- 日期: 2026-10-09
--
-- 背景:
--   历史停机/开机/换绑逻辑缺陷会导致 resource_package.used_count
--   与实际占用不符，典型为“占用无设备”的孤儿额度（如云存包
--   2102739859052634113）。
--
-- 口径（与代码实际统计一致）:
--   云存储(resource_type=1): used_count 应等于“未删除(delete_status=0)
--       且 resource_id 指向该包的设备数”(equipment_camera)。
--   平台推送(resource_type=3): used_count 应等于“未删除且资源类型为空
--       (resource_type_id IS NULL) 的 device_resource 绑定数”，含全部 push_type。
--   AI(resource_type=2): 界面按“已启用算法条数(is_started=1)”实时重算，
--       存储值与展示口径不同，本脚本【不自动订正】，仅提供对账参考。
--
-- 使用步骤:
--   第0步 备份 → 第1步 对账确认 → 第2步 订正(先 BEGIN 观察再 COMMIT) → 第3步 复核
-- =============================================================


-- =============================================================
-- 第0步：备份当前值（留存，便于回滚核对）
-- =============================================================
SELECT id, resource_type, used_count, NOW() AS snapshot_time
FROM resource_package
WHERE delete_status = 0 AND resource_type IN (1, 3)
ORDER BY resource_type, id;


-- =============================================================
-- 第1步：对账（只读，确认偏差规模与方向）
-- =============================================================

-- 1.1 云存储：used_count  vs  实际挂包设备数
SELECT rp.id,
       rp.user_id,
       rp.user_id_cbss,
       rp.order_id,
       rp.total_count,
       rp.used_count                             AS stored_used,
       COALESCE(ec.real_used, 0)                 AS real_used,
       rp.used_count - COALESCE(ec.real_used, 0) AS diff
FROM resource_package rp
LEFT JOIN (
    SELECT resource_id, COUNT(*) AS real_used
    FROM equipment_camera
    WHERE delete_status = 0
      AND resource_id IS NOT NULL
    GROUP BY resource_id
) ec ON ec.resource_id = rp.id
WHERE rp.resource_type = 1
  AND rp.delete_status = 0
  AND rp.used_count <> COALESCE(ec.real_used, 0)
ORDER BY rp.id;

-- 1.2 平台推送：used_count  vs  有效推送绑定数（含全部 push_type）
SELECT rp.id,
       rp.user_id,
       rp.user_id_cbss,
       rp.order_id,
       rp.total_count,
       rp.used_count                             AS stored_used,
       COALESCE(dr.real_used, 0)                 AS real_used,
       rp.used_count - COALESCE(dr.real_used, 0) AS diff
FROM resource_package rp
LEFT JOIN (
    SELECT resource_id, COUNT(*) AS real_used
    FROM device_resource
    WHERE delete_status = 0
      AND resource_type_id IS NULL
    GROUP BY resource_id
) dr ON dr.resource_id = rp.id
WHERE rp.resource_type = 3
  AND rp.delete_status = 0
  AND rp.used_count <> COALESCE(dr.real_used, 0)
ORDER BY rp.id;

-- 1.3 AI（仅参考，不自动订正）
SELECT rp.id,
       rp.user_id,
       rp.user_id_cbss,
       rp.order_id,
       rp.total_count,
       rp.used_count                 AS stored_used,
       COALESCE(dr.real_used, 0)     AS active_bindings
FROM resource_package rp
LEFT JOIN (
    SELECT resource_id, COUNT(*) AS real_used
    FROM device_resource
    WHERE delete_status = 0
      AND resource_type_id IS NOT NULL
    GROUP BY resource_id
) dr ON dr.resource_id = rp.id
WHERE rp.resource_type = 2
  AND rp.delete_status = 0
  AND rp.used_count <> COALESCE(dr.real_used, 0)
ORDER BY rp.id;


-- =============================================================
-- 第2步：订正（把 used_count 校正为实际占用）
--   建议低峰期执行；先 BEGIN、观察影响行数，确认后再 COMMIT。
--   说明：若某包实际占用已超过 total_count（超发/超绑），
--        订正后 used_count 会 > total_count，这是事实值，本脚本不做截断。
-- =============================================================
START TRANSACTION;

-- 2.1 云存储
UPDATE resource_package rp
LEFT JOIN (
    SELECT resource_id, COUNT(*) AS real_used
    FROM equipment_camera
    WHERE delete_status = 0
      AND resource_id IS NOT NULL
    GROUP BY resource_id
) ec ON ec.resource_id = rp.id
SET rp.used_count = COALESCE(ec.real_used, 0)
WHERE rp.resource_type = 1
  AND rp.delete_status = 0
  AND rp.used_count <> COALESCE(ec.real_used, 0);

-- 2.2 平台推送
UPDATE resource_package rp
LEFT JOIN (
    SELECT resource_id, COUNT(*) AS real_used
    FROM device_resource
    WHERE delete_status = 0
      AND resource_type_id IS NULL
    GROUP BY resource_id
) dr ON dr.resource_id = rp.id
SET rp.used_count = COALESCE(dr.real_used, 0)
WHERE rp.resource_type = 3
  AND rp.delete_status = 0
  AND rp.used_count <> COALESCE(dr.real_used, 0);

-- 确认影响行数与预期一致后提交；异常则回滚：
-- COMMIT;
-- ROLLBACK;


-- =============================================================
-- 第3步：复核（重新执行 1.1 / 1.2，结果应为空）
-- =============================================================