package com.joeableframework.mybatisplus.handler;

import com.joeableframework.mybatisplus.entity.CrudEntity;
import org.apache.ibatis.reflection.SystemMetaObject;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AuditMetaObjectHandlerTest {

    private final AuditMetaObjectHandler handler = new AuditMetaObjectHandler();

    @Test
    void fillsMissingVersionAndDeletionStateOnInsert() {
        var entity = new TestEntity();

        handler.insertFill(SystemMetaObject.forObject(entity));

        assertThat(entity.getVersion()).isZero();
        assertThat(entity.getDeleted()).isZero();
    }

    @Test
    void preservesExplicitVersionAndDeletionStateOnInsert() {
        var entity = new TestEntity();
        entity.setVersion(7L);
        entity.setDeleted(1);

        handler.insertFill(SystemMetaObject.forObject(entity));

        assertThat(entity.getVersion()).isEqualTo(7L);
        assertThat(entity.getDeleted()).isEqualTo(1);
    }

    @Test
    void leavesInsertDefaultsUnfilledOnUpdate() {
        var entity = new TestEntity();

        handler.updateFill(SystemMetaObject.forObject(entity));

        assertThat(entity.getVersion()).isNull();
        assertThat(entity.getDeleted()).isNull();
    }

    private static final class TestEntity extends CrudEntity {
    }
}
