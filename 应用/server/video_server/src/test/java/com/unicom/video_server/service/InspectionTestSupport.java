package com.unicom.video_server.service;

final class InspectionTestSupport {
    static {
        Class<?>[] entities = {
            com.unicom.video_server.entity.InspectionTemplateEntity.class,
            com.unicom.video_server.entity.InspectionCategoryEntity.class,
            com.unicom.video_server.entity.InspectionItemEntity.class,
            com.unicom.video_server.entity.InspectionCameraItemRelationEntity.class,
            com.unicom.video_server.entity.InspectionRecordEntity.class,
            com.unicom.video_server.entity.InspectionRecordItemEntity.class,
            com.unicom.video_server.entity.WorkOrderEntity.class,
            com.unicom.video_server.entity.WorkOrderOperationLogEntity.class
        };
        for (Class<?> entity : entities) {
            com.baomidou.mybatisplus.core.MybatisConfiguration configuration = new com.baomidou.mybatisplus.core.MybatisConfiguration();
            org.apache.ibatis.builder.MapperBuilderAssistant assistant = new org.apache.ibatis.builder.MapperBuilderAssistant(configuration, "inspection-test");
            assistant.setCurrentNamespace(entity.getName());
            com.baomidou.mybatisplus.core.metadata.TableInfoHelper.initTableInfo(assistant, entity);
        }
    }

    private InspectionTestSupport() { }

    static void inject(Object target, String name, Object value) {
        try {
            java.lang.reflect.Field field = target.getClass().getDeclaredField(name);
            field.setAccessible(true);
            field.set(target, value);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError(exception);
        }
    }
}
