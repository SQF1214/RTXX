package com.goodyear.xiot.alarm.api.model.constant;

import com.goodyear.xiot.base.exception.BaseErrCodeInterface;

public enum AlarmErrorCodeEnum implements BaseErrCodeInterface {
    success("0000", "成功"), //成功

    PROD_TYPE_EXIST("1001", "产品类型已存在"),
    PROD_TYPE_NOT_EXIST("1002", "产品类型不存在"),
    PROD_TYPE_EXIST_CHILD("1003", "操作失败，该产品类型下存在子级产品类型"),
    PROD_TYPE_EXIST_PROD("1004", "操作失败，该产品类型下存在产品"),
    PROD_TYPE_IS_PARENT("1005", "根级别产品类型下无法添加产品"),
    PROD_USER_AVAILABLE("1006","操作失败，只有产品创建者有操作权限"),

    PROD_EXIST("2001", "产品已存在"),
    PROD_NOT_EXIST("2002", "产品不存在"),
    PROD_EXIST_DEV("2003", "操作失败，该产品下存在设备"),
    PRODID_NOT_NULL("2004", "产品id不能为空"),
    PROD_NO_CAN_NOT_BE_MODIFIED("2005", "产品编号不能修改"),

    DEV_EXIST("3001", "设备不已存在"),
    DEV_NOT_EXIST("3002", "设备不存在"),
    DEV_REPEAT("3003", "设备信息重复"),
    DEVICE_GROUP_OWNERNOTEXISTS("3004","分组持有者不存在"),
    DEVICE_GROUP_PARENTNOTEXISTS("3005","父分组不存在"),
    DEVICE_GROUP_HAVEDEVICE("3006","分组中还存在设备"),
    DEVICE_GROUP_HAVESUB("3007","分组还下存在子分组"),
    DEV_NO_CAN_NOT_BE_MODIFIED("3008", "设备编号不能修改"),

    PROD_MODEL_COMPLETE_SIGN_EXIST("4001", "物模型标识符重复，请检查后再尝试"),

    STRATEGY_ACTIVATED("4001", "该策略当前有正在激活的版本，请先停止后再尝试"),
    STRATEGY_EXIST("4002", "有该产品设备相关的策略存在，请先删除后再尝试"),
    DEVICE_CREATER_AVAILABLE("4003","只允许创建者操作"),


    PROD_SERVICE_NAME_DUP("5001", "服务名称重复"),
    PROD_SERVICE_NOT_EXISTS("5002", "服务不存在"),
    PROD_SERVICE_PARAM_ERR("5003", "参数错误"),
    PROD_SERVICE_SIGN_DUP("5004", "服务标识重复"),
    PROD_SERVICE_PARAM_SIGN_DUP("5005", "服务参数中标识重复"),
    PROD_EVENT_NAME_DUP("5006", "事件名称重复"),
    PROD_EVENT_PARAM_SIGN_DUP("5007", "事件参数中标识重复"),
    PROD_EVENT_NOT_EXISTS("5008", "事件不存在"),

    SIDDHI_REQUEST_ERR("6001", "请求事件引擎异常，请联系管理员或者稍后再试"),
    DEVICE_TAG_NAME_DUP("7001","设备标签重复"),
    DEVICE_TAG_HAVE_DEVICE("7002","该标签下还有设备"),

    STANDARD_PROD_CANNOT_CREATE_DEVICE("7003","标准品类库下不能创建设备"),
    TAG_DUP("7004","标签重复"),
    SYS_PARAMETER_INVALID("9980", "参数不合法"),
    SYS_DATA_ERR("9990", "系统数据异常"),
    SYS_ERR("9999", "系统错误");


    private String code;

    private String msg;

    public String msg() {
        return msg;
    }

    public String code() {
        return code;
    }

    AlarmErrorCodeEnum(String code, String msg) {
        this.code = code;
        this.msg = msg;
    }

    public static AlarmErrorCodeEnum getEnum(int code) {
        for (AlarmErrorCodeEnum ele : AlarmErrorCodeEnum.values()) {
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
    public AlarmErrorCodeEnum setCode(String code) {
        this.code = code;
        return this;
    }

    @Override
    public String getMsg() {
        return msg;
    }

    @Override
    public AlarmErrorCodeEnum setMsg(String msg) {
        this.msg = msg;
        return this;
    }
}
