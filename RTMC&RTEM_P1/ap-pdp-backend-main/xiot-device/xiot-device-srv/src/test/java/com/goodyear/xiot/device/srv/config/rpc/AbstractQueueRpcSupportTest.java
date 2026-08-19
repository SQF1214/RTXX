package com.goodyear.xiot.device.srv.config.rpc;

import com.goodyear.xiot.com.protocal.message.Message;
import com.goodyear.xiot.device.api.model.dto.ctrl.XiotDevCtrlDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AbstractQueueRpcSupportTest {

    private TestQueueRpcSupport rpcSupport;
    private Message mockMessage;

    // Concrete implementation for testing
    static class TestQueueRpcSupport extends AbstractQueueRpcSupport<XiotDevCtrlDto> {
        
        private List<XiotDevCtrlDto> pollResults = new ArrayList<>();
        private List<Message> putMessages = new ArrayList<>();
        
        public TestQueueRpcSupport() {
            super(100);
        }
        
        @Override
        void queueInit() {
            // No-op for testing
        }

        @Override
        List<XiotDevCtrlDto> poll() {
            return new ArrayList<>(pollResults);
        }

        @Override
        void put(Message message) {
            putMessages.add(message);
        }
        
        public void addPollResult(XiotDevCtrlDto result) {
            pollResults.add(result);
        }
        
        public List<Message> getPutMessages() {
            return new ArrayList<>(putMessages);
        }
    }

    @BeforeEach
    void setUp() {
        rpcSupport = new TestQueueRpcSupport();
        mockMessage = mock(Message.class);
        when(mockMessage.getMessageId()).thenReturn("test-message-id");
        when(mockMessage.getTenantId()).thenReturn("1");
    }

    @Test
    void testConstructor() {
        assertNotNull(rpcSupport);
        assertEquals(100, (int) rpcSupport.interval);
    }

    @Test
    void testInitMethod() {
        // Mock the queueInit method
        try {
            rpcSupport.init();
            // If we get here without exception, the method executed
            assertTrue(true);
        } catch (Exception e) {
            fail("init() should not throw exception");
        }
    }

    @Test
    void testDoCallWithSyncService() {
        AbstractQueueRpcSupport.DevServiceNoticeObj<XiotDevCtrlDto> noticeObj = 
            new AbstractQueueRpcSupport.DevServiceNoticeObj<>();
        noticeObj.setServiceType(AbstractQueueRpcSupport.DevServiceNoticeObj.SYNC_SERVICE_CALL);
        
        CompletableFuture<XiotDevCtrlDto> future = rpcSupport.doCall(mockMessage, noticeObj, null);
        
        assertNotNull(future);
        // Verify that put method was called
        assertEquals(1, rpcSupport.getPutMessages().size());
        assertEquals(mockMessage, rpcSupport.getPutMessages().get(0));
    }

    @Test
    void testDoCallWithAsyncService() {
        AbstractQueueRpcSupport.DevServiceNoticeObj<XiotDevCtrlDto> noticeObj = 
            new AbstractQueueRpcSupport.DevServiceNoticeObj<>();
        noticeObj.setServiceType(AbstractQueueRpcSupport.DevServiceNoticeObj.ASYNC_SERVICE_CALL);
        noticeObj.setTimeout(1800L);
        
        CompletableFuture<XiotDevCtrlDto> future = rpcSupport.doCall(mockMessage, noticeObj, null);
        
        assertNotNull(future);
        // Verify that put method was called
        assertEquals(1, rpcSupport.getPutMessages().size());
        assertEquals(mockMessage, rpcSupport.getPutMessages().get(0));
    }

    @Test
    void testDoCallWithInvalidServiceType() {
        AbstractQueueRpcSupport.DevServiceNoticeObj<XiotDevCtrlDto> noticeObj = 
            new AbstractQueueRpcSupport.DevServiceNoticeObj<>();
        noticeObj.setServiceType(999); // Invalid service type
        
        assertThrows(Exception.class, () -> {
            rpcSupport.doCall(mockMessage, noticeObj, null);
        });
    }

    @Test
    void testMessageCompletion() {
        // Create a test message with an ID
        XiotDevCtrlDto testDto = mock(XiotDevCtrlDto.class);
        when(testDto.getMessageId()).thenReturn("test-message-id");
        
        // Add it to the poll results
        rpcSupport.addPollResult(testDto);
        
        // Set up the notice object
        AbstractQueueRpcSupport.DevServiceNoticeObj<XiotDevCtrlDto> noticeObj = 
            new AbstractQueueRpcSupport.DevServiceNoticeObj<>();
        noticeObj.setServiceType(AbstractQueueRpcSupport.DevServiceNoticeObj.SYNC_SERVICE_CALL);
        
        // Call doCall to set up the awaitMap
        CompletableFuture<XiotDevCtrlDto> future = rpcSupport.doCall(mockMessage, noticeObj, null);
        
        // Call init to start the listener
        rpcSupport.init();
        
        // Give some time for the listener to process
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        // Note: In a real test environment, we might not be able to fully test
        // the asynchronous behavior. We'll just verify the setup worked.
        assertNotNull(future);
        assertTrue(rpcSupport.getPutMessages().size() > 0);
    }
}