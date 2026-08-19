package com.goodyear.xiot.gateway.api;

import com.goodyear.xiot.base.exception.BaseErrCodeInterface;

public enum GatewayErrorCodeEnum implements BaseErrCodeInterface {

    TOKEN_ERROR("1001","token异常");

    private String code;

    private String msg;

    public String msg() {
        return msg;
    }

    public String code() {
        return code;
    }

    GatewayErrorCodeEnum(String code, String msg) {
        this.code = code;
        this.msg = msg;
    }

    public static GatewayErrorCodeEnum getEnum(int code) {
        for (GatewayErrorCodeEnum ele : GatewayErrorCodeEnum.values()) {
            if (ele.code().equals(code)) { // NOSONAR
                return ele;
            }
        }
        return null;
    }

    @Override
    public String getCode() {
        return code;
    }

    @Override
    public GatewayErrorCodeEnum setCode(String code) {
        this.code = code;
        return this;
    }

    @Override
    public String getMsg() {
        return msg;
    }

    @Override
    public GatewayErrorCodeEnum setMsg(String msg) {
        this.msg = msg;
        return this;
    }
}
