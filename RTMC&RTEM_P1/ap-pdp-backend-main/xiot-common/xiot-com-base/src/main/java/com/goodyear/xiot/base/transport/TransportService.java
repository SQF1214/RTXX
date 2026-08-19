package com.goodyear.xiot.base.transport;


import com.goodyear.xiot.base.message.DevCtlDto;
import com.goodyear.xiot.base.message.EventDto;
import com.goodyear.xiot.base.message.MetricDto;
import com.goodyear.xiot.base.message.DevCtlDto;
import com.goodyear.xiot.base.message.EventDto;
import com.goodyear.xiot.base.message.MetricDto;

public interface TransportService<T> {
    void sendGwToPlatformMsg(MetricDto dto, TransportServiceCallback<T> callback);
    void recvPlatformToGwMsg(DevCtlDto dto);

    void sendEventMsg(EventDto eventDto, TransportServiceCallback<T> callback);
}
