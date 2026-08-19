package com.goodyear.xiot.device.api.model.constant;

/**
 * 〈功能概述〉<br>
 * 物模型元数据相关常量
 *
 * @className: MetaDataConstant
 * @package: com.goodyear.xiot.device.api.model.constant
 * @author: fred
 * @date: 2022/1/3 9:12
 */
public final class MetaDataConstant {
    private MetaDataConstant() {
        throw new IllegalStateException("该类禁止实例化");
    }

    /*1. 物模型类型常量  */
    public static final String METADATA_TYPE_PROFILES = "profiles";
    public static final String METADATA_TYPE_PROPERTY = "properties";
    public static final String METADATA_TYPE_EVENT = "events";
    public static final String METADATA_TYPE_SERVICE = "services";

    /*2. 物模型数据类型常量*/
    public static final String METADATA_DATATYPE_BOOL = "bool";
    public static final String METADATA_DATATYPE_ENUM = "enum";
    public static final String METADATA_DATATYPE_INT = "int";
    public static final String METADATA_DATATYPE_FLOAT = "float";
    public static final String METADATA_DATATYPE_STRUCT = "struct";
    public static final String METADATA_DATATYPE_TEXT = "text";
    public static final String METADATA_DATATYPE_TIME = "time";
    public static final String METADATA_DATATYPE_IMAGE = "img";
    /**
     * 流媒体地址类型
     */
    public static final String METADATA_DATATYPE_LMT = "lmt";

    /*3.属性固定字段*/
    public static final String PROPERTY_DATATYPE = "dataType";
    public static final String PROPERTY_ACCESS_MODE = "accessMode";
    /**
     * 是否在地图上展示数据(点击图标弹窗展示）
     */
    public static final String PROPERTY_SHOW_IN_MAP = "showInMap";
    /**
     * 控制图例是否默认展示
     */
    public static final String PROPERTY_SHOW_IN_CHART = "showInChart";
    /**
     * 是否在曲线中返回数据（控制图例有无）
     */
    public static final String PROPERTY_RETURN_IN_CHART = "returnInChart";


    //4.事件固定字段


    /*5.通用固定字段*/
    public static final String MODEL_STRUCT = "structDto";
    public static final String MODEL_TYPE = "type";
    public static final String MODEL_NAME = "name";
    public static final String MODEL_METRIC = "sign";
    public static final String MODEL_SPECS = "specs";
    public static final String MODEL_UNIT = "unit";
    public static final String MODEL_OUTPUT_DATA = "outputData";
    public static final String MODEL_INPUT_DATA = "inputData";

    public static final String MODEL_TEXT_LENGTH = "length";
    public static final String MODEL_INT_MIN = "min";
    public static final String MODEL_INT_MAX = "max";
    public static final String MODEL_INT_STEP = "step";
    public static final String MODEL_STORE_POLICY = "storePolicy";


    /*6.服务固定字段*/
    /* 字段名 */
    public static final String SERVICE_CALL_TYPE = "callType";
    /*异步调用*/
    public static final String ASYNC_CALL = "async";
    /*同步调用*/
    public static final String SYNC_CALL = "sync";


}
