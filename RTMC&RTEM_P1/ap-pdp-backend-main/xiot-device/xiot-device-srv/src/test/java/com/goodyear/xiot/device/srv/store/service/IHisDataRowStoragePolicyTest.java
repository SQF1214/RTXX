package com.goodyear.xiot.device.srv.store.service;

import com.goodyear.xiot.device.api.model.constant.DeviceConstant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IHisDataRowStoragePolicyTest {

    @Mock
    private HisDataStorageEngine hisDataStorageEngine;

    @InjectMocks
    private IHisDataRowStoragePolicy rowStoragePolicy;

    @Test
    void testGetId() {
        assertEquals(DeviceConstant.ROW_STORE_POLICY, rowStoragePolicy.getId());
    }

    @Test
    void testGetName() {
        assertEquals("默认-行式存储", rowStoragePolicy.getName());
    }

    @Test
    void testGetDescription() {
        assertEquals("每个设备的每一个属性为一行数据.适合设备每次上报部分属性.", rowStoragePolicy.getDescription());
    }
}