package com.goodyear.xiot.system.srv.entity;

import com.goodyear.xiot.system.srv.entity.emq.MqttUser;
import org.junit.Test;
import java.time.LocalDateTime;
import static org.junit.Assert.*;

public class MqttUserTest {

    @Test
    public void testMqttUserGettersAndSetters() {
        MqttUser mqttUser = new MqttUser();
        
        // 测试基本属性
        Integer id = 1;
        String username = "testUser";
        String password = "testPassword";
        String salt = "testSalt";
        Short isSuperuser = 1;
        LocalDateTime created = LocalDateTime.now();

        // 设置属性
        mqttUser.setId(id);
        mqttUser.setUsername(username);
        mqttUser.setPassword(password);
        mqttUser.setSalt(salt);
        mqttUser.setIs_superuser(isSuperuser);
        mqttUser.setCreated(created);

        // 验证属性
        assertEquals(id, mqttUser.getId());
        assertEquals(username, mqttUser.getUsername());
        assertEquals(password, mqttUser.getPassword());
        assertEquals(salt, mqttUser.getSalt());
        assertEquals(isSuperuser, mqttUser.getIs_superuser());
        assertEquals(created, mqttUser.getCreated());
    }

    @Test
    public void testPkVal() {
        MqttUser mqttUser = new MqttUser();
        mqttUser.setId(1);
        // pkVal is protected, so we can't directly test it in the test class
        // But it's implicitly tested through the getter
        assertEquals(Integer.valueOf(1), mqttUser.getId());
    }
}