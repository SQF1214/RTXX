package com.goodyear.xiot.access.dataGenerator;

import com.goodyear.xiot.access.dto.ElcMsData;
import com.goodyear.xiot.access.dto.PHData;
import com.goodyear.xiot.access.kafka.PropertyPostMessage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class LineInProdMessageGenerator {
    public static List<PropertyPostMessage> createMessages(PHData phData) {
        List<PropertyPostMessage> messages = new ArrayList<>();
        messages.add(createMessage(phData));
        return messages;
    }

    private static PropertyPostMessage createMessage(PHData phData) {
        Map<String, Object> properties = new HashMap<>();
        properties.put("DateTime", phData.getDateTime());
        properties.put("Line_in_prod", phData.getLine_in_prod());
        properties.put("pcode", phData.getPcode());
        properties.put("prod_speed_takeaway", phData.getProd_speed_takeaway());
        return MessageBuilder.buildLine_in_prodMessage("EXT3LINEINPROD", properties, phData);
    }
}
