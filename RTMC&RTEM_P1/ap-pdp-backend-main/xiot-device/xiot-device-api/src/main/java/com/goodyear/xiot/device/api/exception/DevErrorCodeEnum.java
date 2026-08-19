package com.goodyear.xiot.device.api.exception;

import com.goodyear.xiot.base.exception.BaseErrCodeInterface;

@SuppressWarnings("ALL")
public enum DevErrorCodeEnum implements BaseErrCodeInterface {
    SUCCESS("0000", "成功"),
    USER_INFO_NOT_PROVIDE("90001", "未识别到用户信息"),
    WRONG_USER_TYPE("90002", "错误的用户类型请检查"),
    INCORRECT_DATA_FORMAT("90003", "数据格式不正确，请检查"),
    WRONG_MODULE_TYPE("90004", "错误的模块类型，请检查"),
    WRONG_SERVICE_TYPE("90005", "错误的服务类型，请检查"),
    CANNOT_CONNECT_ES("90006", "第三方数据存储出错"),
    NO_MODEL_METADATA("90007", "未找到物模型"),
    SQL_EXECUTE_ERROR("90008", "数据库查询出现错误"),
    DATABASE_CONSTRAINT_VIOLATION("90009", "违反数据库约束"),
    JSON_PARSE_ERROR("90010", "JSON解析失败"),
    ES_CONTENT_PARSE("90011", "es查询结果解析异常，请查看日志");

    private String code;
    private String msg;

    DevErrorCodeEnum(String code, String msg) {
        this.code = code;
        this.msg = msg;
    }

    public static DevErrorCodeEnum getEnum(String code) {
        for (DevErrorCodeEnum ele : DevErrorCodeEnum.values()) {
            if (ele.getCode().equals(code)) {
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
    public DevErrorCodeEnum setCode(String code) {
        this.code = code;
        return this;
    }

    @Override
    public String getMsg() {
        return msg;
    }

    @Override
    public DevErrorCodeEnum setMsg(String msg) {
        this.msg = msg;
        return this;
    }
}
