package com.goodyear.xiot.gateway.constant;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RedisConstantTest {

    @Test
    void testRedisConstantValues() {
        assertEquals("AUTH:RESOURCE_ROLES_MAP", RedisConstant.RESOURCE_ROLES_MAP);
    }
}