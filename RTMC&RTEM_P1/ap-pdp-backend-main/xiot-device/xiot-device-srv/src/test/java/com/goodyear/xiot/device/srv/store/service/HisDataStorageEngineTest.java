package com.goodyear.xiot.device.srv.store.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HisDataStorageEngineTest {

    @Test
    void testConstants() {
        assertEquals("timestamp", HisDataStorageEngine.TIME_FIELD);
    }

    // Note: HisDataStorageEngine is an interface, so we're just testing the constant
}