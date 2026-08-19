package com.goodyear.xiot.base.exception;

public interface BaseErrCodeInterface {

    String code = null;
    String msg = null;

    String getCode();

    BaseErrCodeInterface setCode(String code);

    String getMsg();

    BaseErrCodeInterface setMsg(String msg);
}
