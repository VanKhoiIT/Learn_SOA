package com.example.workflow;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ServiceProxyControllerTest {
    @Test void routesOnlyAssignmentApis() {
        assertEquals(8080, ServiceProxyController.port("POST", "/login"));
        assertEquals(8081, ServiceProxyController.port("GET", "/products/123"));
        assertEquals(8082, ServiceProxyController.port("POST", "/order_items"));
        assertEquals(8082, ServiceProxyController.port("PUT", "/orders/1"));
        assertEquals(8083, ServiceProxyController.port("POST", "/reports/orders"));
        assertEquals(8083, ServiceProxyController.port("GET", "/reports/products/1"));
        assertEquals(-1, ServiceProxyController.port("DELETE", "/orders/1"));
        assertEquals(-1, ServiceProxyController.port("GET", "/products/../../admin"));
        assertEquals(-1, ServiceProxyController.port("GET", "/h2-console"));
        assertEquals(-1, ServiceProxyController.port("POST", "/products"));
    }
}
