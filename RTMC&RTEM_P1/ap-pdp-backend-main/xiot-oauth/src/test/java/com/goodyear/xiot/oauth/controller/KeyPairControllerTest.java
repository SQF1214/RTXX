//package com.goodyear.xiot.oauth.controller;
//
//import com.goodyear.xiot.oauth.controller.KeyPairController;
//import org.junit.jupiter.api.Test;
//import org.springframework.boot.test.context.SpringBootTest;
//
//import java.security.KeyPair;
//import java.security.KeyPairGenerator;
//import java.security.NoSuchAlgorithmException;
//import java.util.Map;
//
//import static org.junit.jupiter.api.Assertions.*;
//import static org.mockito.Mockito.*;
//
//@SpringBootTest
//public class KeyPairControllerTest {
//
//    @Test
//    public void testGetKey() throws NoSuchAlgorithmException {
//        // 生成一个密钥对用于测试
//        KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance("RSA");
//        keyPairGenerator.initialize(2048);
//        KeyPair keyPair = keyPairGenerator.generateKeyPair();
//
//        KeyPairController controller = new KeyPairController(keyPair);
//
//        Map<String, Object> key = controller.getKey();
//
//        assertNotNull(key);
//        assertTrue(key.containsKey("keys"));
//        assertFalse(((java.util.List<?>) key.get("keys")).isEmpty());
//    }
//}