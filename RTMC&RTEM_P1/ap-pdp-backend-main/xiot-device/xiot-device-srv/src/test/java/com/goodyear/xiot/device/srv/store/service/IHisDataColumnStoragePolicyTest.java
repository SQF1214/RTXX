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
class IHisDataColumnStoragePolicyTest {

    @Mock
    private HisDataStorageEngine hisDataStorageEngine;

    @InjectMocks
    private IHisDataColumnStoragePolicy columnStoragePolicy;

    @Test
    void testGetId() {
        assertEquals(DeviceConstant.COLUMN_STORE_POLICY, columnStoragePolicy.getId());
    }

    @Test
    void testGetName() {
        assertEquals("默认-列式存储", columnStoragePolicy.getName());
    }

    @Test
    void testGetDescription() {
        assertEquals("每个设备的全部属性为一行数据.需要设备每次上报全部属性.", columnStoragePolicy.getDescription());
    }
}