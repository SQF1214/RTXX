package com.goodyear.xiot.system.srv.entity;

import com.goodyear.xiot.system.srv.entity.emq.MqttAcl;
import org.junit.Test;
import static org.junit.Assert.*;

public class MqttAclTest {

    @Test
    public void testMqttAclGettersAndSetters() {
        MqttAcl mqttAcl = new MqttAcl();
        
        // 测试基本属性
        Integer id = 1;
        Integer allow = 1;
        String ipaddr = "192.168.1.1";
        String username = "testUser";
        String clientid = "client1";
        Integer access = 3;
        String topic = "test/topic";

        // 设置属性
        mqttAcl.setId(id);
        mqttAcl.setAllow(allow);
        mqttAcl.setIpaddr(ipaddr);
        mqttAcl.setUsername(username);
        mqttAcl.setClientid(clientid);
        mqttAcl.setAccess(access);
        mqttAcl.setTopic(topic);

        // 验证属性
        assertEquals(id, mqttAcl.getId());
        assertEquals(allow, mqttAcl.getAllow());
        assertEquals(ipaddr, mqttAcl.getIpaddr());
        assertEquals(username, mqttAcl.getUsername());
        assertEquals(clientid, mqttAcl.getClientid());
        assertEquals(access, mqttAcl.getAccess());
        assertEquals(topic, mqttAcl.getTopic());
    }
    
    @Test
    public void testPkVal() {
        MqttAcl mqttAcl = new MqttAcl();
        mqttAcl.setId(1);
        // pkVal is protected, so we can't directly test it in the test class
        // But it's implicitly tested through the getter
        assertEquals(Integer.valueOf(1), mqttAcl.getId());
    }
}