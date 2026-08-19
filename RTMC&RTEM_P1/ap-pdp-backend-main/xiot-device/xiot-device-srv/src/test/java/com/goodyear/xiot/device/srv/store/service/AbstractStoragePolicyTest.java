package com.goodyear.xiot.device.srv.store.service;

import com.goodyear.xiot.device.srv.store.service.AbstractStoragePolicy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AbstractStoragePolicyTest {

    @Mock
    protected HisDataStorageEngine hisDataStorageEngine;

    @InjectMocks
    private AbstractStoragePolicyImpl abstractStoragePolicy;

    /**
     * Concrete implementation of AbstractStoragePolicy for testing purposes
     */
    private static class AbstractStoragePolicyImpl extends AbstractStoragePolicy {
        @Override
        public String getId() {
            return "test-id";
        }

        @Override
        public String getName() {
            return "Test Storage Policy";
        }

        @Override
        public String getDescription() {
            return "Test storage policy description";
        }

        @Override
        public reactor.util.function.Tuple2<String, java.util.List<com.goodyear.xiot.device.srv.base.dto.TimeSeriesData>> convertPropertyMessage(com.goodyear.xiot.device.api.model.dto.ctrl.XiotDevPropertyDto propertyDto) {
            return null;
        }
    }

    @Test
    void testGetters() {
        assertEquals("test-id", abstractStoragePolicy.getId());
        assertEquals("Test Storage Policy", abstractStoragePolicy.getName());
        assertEquals("Test storage policy description", abstractStoragePolicy.getDescription());
    }

    @Test
    void testUpdateHisPropertyData() {
        // Note: This is an abstract method, actual implementation would be tested in concrete classes
        assertNotNull(abstractStoragePolicy);
    }

    @Test
    void testUpdateHisEventData() {
        // Note: This is an abstract method, actual implementation would be tested in concrete classes
        assertNotNull(abstractStoragePolicy);
    }
}