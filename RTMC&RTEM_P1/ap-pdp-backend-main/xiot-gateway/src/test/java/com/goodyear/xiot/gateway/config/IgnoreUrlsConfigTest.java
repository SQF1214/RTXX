package com.goodyear.xiot.gateway.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class IgnoreUrlsConfigTest {

    @Test
    void testIgnoreUrlsConfigGettersAndSetters() {
        IgnoreUrlsConfig config = new IgnoreUrlsConfig();
        
        List<String> urls = Arrays.asList("/test1", "/test2");
        List<String> encryptedUrls = Arrays.asList("/encrypted1", "/encrypted2");
        List<String> decryptedUrls = Arrays.asList("/decrypted1", "/decrypted2");
        
        config.setUrls(urls);
        config.setEncryptedUrls(encryptedUrls);
        config.setDecryptedUrls(decryptedUrls);
        
        assertEquals(urls, config.getUrls());
        assertEquals(encryptedUrls, config.getEncryptedUrls());
        assertEquals(decryptedUrls, config.getDecryptedUrls());
    }

    @Test
    void testIgnoreUrlsConfigDefaultValues() {
        IgnoreUrlsConfig config = new IgnoreUrlsConfig();
        
        assertNull(config.getUrls());
        assertNull(config.getEncryptedUrls());
        assertNull(config.getDecryptedUrls());
    }
}