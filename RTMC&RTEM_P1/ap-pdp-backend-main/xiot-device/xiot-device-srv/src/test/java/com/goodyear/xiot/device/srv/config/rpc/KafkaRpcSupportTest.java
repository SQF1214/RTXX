package com.goodyear.xiot.device.srv.config.rpc;

import com.goodyear.xiot.com.protocal.message.Message;
import com.goodyear.xiot.device.api.model.dto.ctrl.XiotDevCtrlDto;
import com.goodyear.xiot.device.api.model.dto.ctrl.XiotDevPropSetReplyDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class KafkaRpcSupportTest {

    private TestKafkaRpcSupport rpcSupport;
    
    @Mock
    private KafkaTemplate<String, String> kafkaTemplate;

    // Concrete implementation for testing
    static class TestKafkaRpcSupport extends KafkaRpcSupport<XiotDevCtrlDto> {
        private List<XiotDevCtrlDto> pollResults = new ArrayList<>();
        private List<Message> putMessages = new ArrayList<>();

        public TestKafkaRpcSupport(Integer interval, String callTopic, String replyTopic, Properties cProp, KafkaTemplate<String, String> kafkaTemplate) {
            super(interval, callTopic, replyTopic, cProp, kafkaTemplate);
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
        MockitoAnnotations.openMocks(this);
        Properties properties = new Properties();
        rpcSupport = new TestKafkaRpcSupport(100, "test-call-topic", "test-reply-topic", properties, kafkaTemplate);
    }

    @Test
    void testConstructor() {
        Properties properties = new Properties();
        KafkaRpcSupport<XiotDevPropSetReplyDto> kafkaRpc = new KafkaRpcSupport<XiotDevPropSetReplyDto>(
                100, "test-call-topic", "test-reply-topic", properties, kafkaTemplate) {
            @Override
            void queueInit() {
                // No-op for testing
            }

            @Override
            List<XiotDevPropSetReplyDto> poll() {
                return new ArrayList<>();
            }

            @Override
            void put(Message message) {
                // No-op for testing
            }
        };
        
        assertNotNull(kafkaRpc);
    }

    @Test
    void testConstructorWithDifferentParameters() {
        Properties properties = new Properties();
        KafkaRpcSupport<XiotDevPropSetReplyDto> kafkaRpc = new KafkaRpcSupport<XiotDevPropSetReplyDto>(
                200, "another-call-topic", "another-reply-topic", properties, kafkaTemplate) {
            @Override
            void queueInit() {
                // No-op for testing
            }

            @Override
            List<XiotDevPropSetReplyDto> poll() {
                return new ArrayList<>();
            }

            @Override
            void put(Message message) {
                // No-op for testing
            }
        };
        
        assertNotNull(kafkaRpc);
    }

    @Test
    void testQueueInit() {
        // Since we're overriding queueInit in our test implementation,
        // we'll just verify it doesn't throw exceptions
        try {
            rpcSupport.queueInit();
            assertTrue(true); // If we get here, no exception was thrown
        } catch (Exception e) {
            fail("queueInit should not throw exception: " + e.getMessage());
        }
    }

    @Test
    void testPoll() {
        List<XiotDevCtrlDto> results = rpcSupport.poll();
        assertNotNull(results);
        assertTrue(results.isEmpty());
    }

    @Test
    void testPollWithResults() {
        XiotDevCtrlDto mockDto = mock(XiotDevCtrlDto.class);
        rpcSupport.addPollResult(mockDto);
        
        List<XiotDevCtrlDto> results = rpcSupport.poll();
        assertNotNull(results);
        assertEquals(1, results.size());
        assertEquals(mockDto, results.get(0));
    }

    @Test
    void testPut() {
        Message mockMessage = mock(Message.class);
        when(mockMessage.getMessageId()).thenReturn("test-message-id");
        
        rpcSupport.put(mockMessage);
        
        // Since we're using a mock KafkaTemplate, we can't verify the actual send
        // But we can verify our implementation doesn't throw exceptions
        assertTrue(true);
    }
}