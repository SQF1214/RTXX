package com.goodyear.xiot.base.transport;

public interface TransportServiceCallback<T> {
    void onSuccess(T msg);
    void onError(Throwable e);
}
