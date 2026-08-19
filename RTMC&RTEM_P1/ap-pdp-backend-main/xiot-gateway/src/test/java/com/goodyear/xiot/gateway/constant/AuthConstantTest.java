package com.goodyear.xiot.gateway.constant;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AuthConstantTest {

    @Test
    void testAuthConstantValues() {
        assertEquals("ROLE_", AuthConstant.AUTHORITY_PREFIX);
        assertEquals("authorities", AuthConstant.AUTHORITY_CLAIM_NAME);
    }
}