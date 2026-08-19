package com.goodyear.xiot.base.event;

import java.util.Map;

/**
 * @program: xiot_platform
 * @description:
 * @author: hcy
 * @create: 2021-04-25 14:07
 */

public class XiotEvent {
    private String name;
    private Object data;
    private Map<Object,Object> userInfo;


    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Object getData() {
        return data;
    }

    public void setData(Object data) {
        this.data = data;
    }

    public Map<Object, Object> getUserInfo() {
        return userInfo;
    }

    public void setUserInfo(Map<Object, Object> userInfo) {
        this.userInfo = userInfo;
    }
}