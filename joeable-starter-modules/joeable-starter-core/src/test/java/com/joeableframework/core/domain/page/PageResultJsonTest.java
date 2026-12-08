package com.joeableframework.core.domain.page;

import com.joeableframework.core.domain.result.R;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import org.junit.jupiter.api.Test;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PageResultJsonTest {

    @Test
    void roundTripsTheResponseAndItsGenericPageItems() {
        JsonMapper mapper = JsonMapper.builder().build();
        OrderItem item = new OrderItem();
        item.setOrderCode("ORD-1001");

        String json = mapper.writeValueAsString(R.ok(new PageResult<>(List.of(item), 42)));
        var response = mapper.readTree(json);
        assertEquals(3, response.size());
        assertEquals(0, response.path("code").asInt());
        assertEquals("调用成功", response.path("message").asString());
        var data = response.path("data");
        assertEquals(2, data.size());
        assertTrue(data.path("total").isIntegralNumber());
        assertEquals(42, data.path("total").asLong());
        assertEquals("ORD-1001", data.path("items").path(0).path("orderCode").asString());

        R<PageResult<OrderItem>> restored = mapper.readValue(json, new TypeReference<>() {});
        assertEquals(42, restored.getData().getTotal());
        assertEquals("ORD-1001", restored.getData().getItems().getFirst().getOrderCode());

        var emptyPage = mapper.valueToTree(new PageResult<>(List.of(), 42));
        assertTrue(emptyPage.path("items").isArray());
        assertEquals(0, emptyPage.path("items").size());
        assertEquals(42, emptyPage.path("total").asLong());
    }

    @Getter
    @Setter
    @Schema(description = "测试订单条目")
    static class OrderItem {
        @Schema(description = "订单编号", example = "ORD-1001")
        private String orderCode;
    }
}
