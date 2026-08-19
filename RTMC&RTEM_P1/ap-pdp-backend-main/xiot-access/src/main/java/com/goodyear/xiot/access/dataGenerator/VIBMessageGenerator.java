package com.goodyear.xiot.access.dataGenerator;

import com.goodyear.xiot.access.dto.PHData;
import com.goodyear.xiot.access.dto.VibData;
import com.goodyear.xiot.access.kafka.PropertyPostMessage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class VIBMessageGenerator {
    public static List<PropertyPostMessage> createMessages(VibData vibData) {
        List<PropertyPostMessage> messages = new ArrayList<>();
        messages.add(createMessage(vibData));
        return messages;
    }

    private static PropertyPostMessage createMessage(VibData vibData) {
        Map<String, Object> properties = new HashMap<>();
        properties.put("time", vibData.getTime());
        properties.put("channel", vibData.getChannel());
        properties.put("location", vibData.getLocation());
        properties.put("result1", vibData.getResult1());
        properties.put("result2", vibData.getResult2());
        properties.put("result3", vibData.getResult3());
        properties.put("alarm1", vibData.getAlarm1());
        properties.put("alarm2", vibData.getAlarm2());
        return MessageBuilder.buildVIBMessage("VIBRATION", properties, vibData);
    }
}
