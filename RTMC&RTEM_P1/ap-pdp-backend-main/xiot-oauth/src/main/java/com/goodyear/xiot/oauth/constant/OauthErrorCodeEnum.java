package com.goodyear.xiot.oauth.constant;

import com.goodyear.xiot.base.exception.BaseErrCodeInterface;

public enum OauthErrorCodeEnum implements BaseErrCodeInterface {
    success("0000", "成功"), //成功
    ACCOUNT_DISABLED("1001", "该账户已被禁用，请联系管理员!");


    private String code;

    private String msg;

    public String msg() {
        return msg;
    }

    public String code() {
        return code;
    }

    OauthErrorCodeEnum(String code, String msg) {
        this.code = code;
        this.msg = msg;
    }

    public static OauthErrorCodeEnum getEnum(int code) {
        for (OauthErrorCodeEnum ele : OauthErrorCodeEnum.values()) {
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
    public OauthErrorCodeEnum setCode(String code) {
        this.code = code;
        return this;
    }

    @Override
    public String getMsg() {
        return msg;
    }

    @Override
    public OauthErrorCodeEnum setMsg(String msg) {
        this.msg = msg;
        return this;
    }
}
