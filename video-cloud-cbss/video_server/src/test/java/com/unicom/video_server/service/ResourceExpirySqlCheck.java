package com.unicom.video_server.service;

import com.unicom.handler.ServiceException;
import com.unicom.video_server.entity.ResourceExpiryBindingEntity;
import com.unicom.video_server.entity.ResourcePackageEntity;
import com.unicom.video_server.mapper.ResourceExpiryMapper;
import com.unicom.video_server.mapper.ResourcePackageMapper;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.session.SqlSessionFactoryBuilder;
import org.mybatis.spring.SqlSessionTemplate;
import org.mybatis.spring.transaction.SpringManagedTransactionFactory;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 可选本机 SQL/事务自检：使用已安装的 H2 1.4.200（MySQL模式），不新增项目依赖。
 * 这不是 MySQL/API验收；命名锁仍需在真实MySQL多连接环境单独验证。
 */
public class ResourceExpirySqlCheck {
    private static int checks;
    public static void main(String[] args) throws Exception {
        DriverManagerDataSource ds = new DriverManagerDataSource("jdbc:h2:mem:p05;MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        JdbcTemplate jdbc = new JdbcTemplate(ds);
        jdbc.execute("CREATE TABLE resource_package(id BIGINT PRIMARY KEY, resource_type INT, resource_type_id INT, delete_status INT, start_date DATETIME, end_date DATETIME, used_count INT, total_count INT)");
        jdbc.execute("CREATE TABLE device_resource(id BIGINT PRIMARY KEY, equipment_id BIGINT, resource_id BIGINT, resource_type_id INT, push_type INT, delete_status INT, delete_method INT, create_time DATETIME, update_time DATETIME, expire_sync_status INT, expire_retry_count INT DEFAULT 0, expire_next_retry_time DATETIME, expire_last_error VARCHAR(255))");
        jdbc.execute("CREATE TABLE resource_package_type(id INT PRIMARY KEY, scene_id INT, delete_status INT)");
        jdbc.execute("CREATE TABLE resource_scene_algorithm(scene_id INT, algorithm_id INT, delete_status INT)");
        jdbc.execute("CREATE TABLE rollback_proof(id INT)");
        Configuration configuration = new Configuration(new Environment("p05-isolated", new SpringManagedTransactionFactory(), ds));
        configuration.setMapUnderscoreToCamelCase(true);
        try (InputStream xml = ResourceExpirySqlCheck.class.getResourceAsStream("/mapper/ResourceExpiryMapper.xml")) {
            if (xml == null) throw new IllegalStateException("Mapper XML missing");
            new XMLMapperBuilder(xml, configuration, "mapper/ResourceExpiryMapper.xml", configuration.getSqlFragments()).parse();
        }
        ResourceExpiryMapper mapper = new SqlSessionTemplate(new SqlSessionFactoryBuilder().build(configuration)).getMapper(ResourceExpiryMapper.class);
        ResourcePackageMapper packages = mock(ResourcePackageMapper.class);
        when(packages.lockForBinding(anyLong())).thenAnswer(call -> jdbc.queryForObject(
                "SELECT id, resource_type, delete_status, used_count FROM resource_package WHERE id=? FOR UPDATE",
                (rs, row) -> { ResourcePackageEntity p = new ResourcePackageEntity(); p.setId(rs.getLong("id"));
                    p.setResourceType(rs.getInt("resource_type")); p.setDeleteStatus(rs.getInt("delete_status"));
                    p.setUsedCount(rs.getInt("used_count")); return p; }, (Long) call.getArgument(0)));
        ResourceExpiryLocalTxService local = local(ds, mapper, packages);
        LocalDateTime now = LocalDateTime.of(2026, 11, 16, 12, 0);
        LocalDateTime today = now.toLocalDate().atStartOfDay();
        insert(jdbc, 101, 2, "2026-01-01 00:00:00", "2026-11-15 23:59:59", 1);
        insert(jdbc, 102, 3, "2026-01-01 00:00:00", "2026-11-13 01:00:00", 2);
        insert(jdbc, 103, 2, "2026-01-01 00:00:00", "2026-11-16 00:00:00", 3);
        insert(jdbc, 104, 2, "2026-01-01 00:00:00", "2026-11-20 12:00:00", 4);
        insert(jdbc, 105, 2, "2026-01-01 00:00:00", null, 5);
        insert(jdbc, 106, 1, "2026-01-01 00:00:00", "2026-11-10 00:00:00", 6);
        insert(jdbc, 107, 2, null, "2026-11-10 00:00:00", 7);
        insert(jdbc, 108, 2, "2026-11-17 00:00:00", "2026-11-20 00:00:00", 8);
        check(ids(mapper.listCandidates(0, today, now, false)).equals(Arrays.asList(1L, 2L)), "catch-up excludes today/cloud/null dates");
        check(ids(mapper.listCandidates(1, today, now, false)).equals(Collections.singletonList(2L)), "cursor advances");
        check(mapper.countInvalidDates() == 2, "null dates diagnosed");
        check(!mapper.isExpired(103L, today), "end day excluded from expiry");
        check(mapper.isExpired(101L, today) && !mapper.isExpired(108L, today), "only expired resource eligible");
        check(!mapper.isExpired(105L, today) && !mapper.isExpired(107L, today), "null dates excluded from expiry");
        check(!mapper.isExpired(106L, today), "cloud excluded from expiry");
        jdbc.update("INSERT INTO resource_package_type VALUES(10,20,0)");
        jdbc.update("INSERT INTO resource_scene_algorithm VALUES(20,301,0)");
        check(mapper.hasAlgorithmSupport(201L, 301L, now, today), "other valid algorithm package supports capability");
        jdbc.update("UPDATE device_resource SET delete_status=1 WHERE resource_id IN (103,104)");
        check(!mapper.hasAlgorithmSupport(201L, 301L, now, today), "expired or deleted relations cannot support capability");
        ResourceExpiryBindingEntity one = mapper.listCandidates(0, today, now, false).get(0);
        local.release(one, today);
        local.release(one, today);
        check(jdbc.queryForObject("SELECT used_count FROM resource_package WHERE id=101", Integer.class) == 0, "reentry releases once");
        check(ids(mapper.listCandidates(0, today, now, true)).equals(Collections.singletonList(1L)), "crash resumes deleted pending association");
        try {
            local.complete(1L, () -> { jdbc.update("INSERT INTO rollback_proof VALUES(1)"); throw new ServiceException("injected failure"); });
            throw new AssertionError("expected completion rollback");
        } catch (ServiceException expected) { }
        check(jdbc.queryForObject("SELECT COUNT(1) FROM rollback_proof", Integer.class) == 0
                && jdbc.queryForObject("SELECT expire_sync_status FROM device_resource WHERE id=1", Integer.class) == 0, "completion and side effects roll back together");
        ResourceExpiryMapper failing = spy(mapper);
        doThrow(new ServiceException("injected quota failure")).when(failing).releaseQuota(102L);
        ResourceExpiryLocalTxService failureLocal = local(ds, failing, packages);
        ResourceExpiryBindingEntity two = mapper.listCandidates(1, today, now, false).get(0);
        try { failureLocal.release(two, today); throw new AssertionError("expected release rollback"); }
        catch (ServiceException expected) { }
        check(jdbc.queryForObject("SELECT delete_status FROM device_resource WHERE id=2", Integer.class) == 0
                && jdbc.queryForObject("SELECT used_count FROM resource_package WHERE id=102", Integer.class) == 1, "release and outbox roll back with quota failure");
        jdbc.update("UPDATE resource_package SET used_count=0 WHERE id=102");
        local.release(two, today);
        check(jdbc.queryForObject("SELECT used_count FROM resource_package WHERE id=102", Integer.class) == 0, "zero quota never negative");
        local.fail(2L, "P05-test-safe-error");
        check(jdbc.queryForObject("SELECT expire_retry_count FROM device_resource WHERE id=2", Integer.class) == 1, "retry failure persisted");
        LocalDateTime later = LocalDateTime.now(ResourceExpiryService.BUSINESS_ZONE).plusMinutes(10);
        check(ids(mapper.listCandidates(1, today, later, true)).contains(2L), "deleted failed relation retried when due");
        local.complete(1L, () -> {}); local.complete(2L, () -> {});
        check(local.release(one, today) == null && mapper.listCandidates(0, today, later, true).isEmpty(), "completed work has no pending side effect");
        insert(jdbc, 109, 3, "2026-01-01 00:00:00", "2026-11-12 23:59:59", 9);
        insert(jdbc, 110, 2, "2026-01-01 00:00:00", "2026-11-12 23:59:59", 10);
        insert(jdbc, 111, 2, "2026-01-01 00:00:00", "2026-11-13 00:00:00", 11);
        insert(jdbc, 112, 2, "2026-01-01 00:00:00", "2026-11-15 23:59:59", 12);
        insert(jdbc, 113, 3, "2026-01-01 00:00:00", "2026-11-13 00:00:00", 13);
        jdbc.update("UPDATE device_resource SET delete_status=1, delete_method=1, expire_sync_status=2, update_time=? WHERE id IN (10,11)", now);
        jdbc.update("UPDATE device_resource SET delete_status=1, delete_method=1, expire_sync_status=0 WHERE id=12");
        check(ids(mapper.listCandidates(0, today, now, false)).equals(Arrays.asList(11L, 12L, 13L)),
                "main sweep includes three-day boundary and excludes older push and failed algorithm records");
        check(ids(mapper.listCandidates(0, today, now, true)).equals(Arrays.asList(11L, 12L)),
                "retry sweep excludes older failures even when recently updated");
        jdbc.update("UPDATE device_resource SET expire_next_retry_time=? WHERE id=11", now.plusMinutes(5));
        check(ids(mapper.listCandidates(0, today, now, true)).equals(Collections.singletonList(12L)),
                "three-day window still respects next retry time");
        System.out.println("P05 SQL/transaction checks passed: " + checks + " (isolated H2, not MySQL acceptance)");
    }

    private static ResourceExpiryLocalTxService local(DriverManagerDataSource ds, ResourceExpiryMapper mapper, ResourcePackageMapper packages) throws Exception {
        ResourceExpiryLocalTxService service = new ResourceExpiryLocalTxService();
        ResourceExpiryServiceTest.inject(service, "resourceExpiryMapper", mapper);
        ResourceExpiryServiceTest.inject(service, "resourcePackageMapper", packages);
        ProxyFactory proxy = new ProxyFactory(service); proxy.setProxyTargetClass(true);
        proxy.addAdvice(new TransactionInterceptor(new DataSourceTransactionManager(ds), new AnnotationTransactionAttributeSource()));
        return (ResourceExpiryLocalTxService) proxy.getProxy();
    }
    private static void insert(JdbcTemplate jdbc, int resource, int type, String start, String end, int binding) {
        jdbc.update("INSERT INTO resource_package VALUES(?,?,10,0,?,?,1,10)", resource, type, start, end);
        jdbc.update("INSERT INTO device_resource(id,equipment_id,resource_id,resource_type_id,push_type,delete_status,delete_method) VALUES(?,201,?,?,?,0,0)", binding, resource, type == 3 ? null : 10, type == 3 ? 1 : 0);
    }
    private static List<Long> ids(List<ResourceExpiryBindingEntity> list) { return list.stream().map(ResourceExpiryBindingEntity::getId).collect(Collectors.toList()); }
    private static void check(boolean condition, String description) { if (!condition) throw new AssertionError(description); checks++; System.out.println("PASS: " + description); }
}
