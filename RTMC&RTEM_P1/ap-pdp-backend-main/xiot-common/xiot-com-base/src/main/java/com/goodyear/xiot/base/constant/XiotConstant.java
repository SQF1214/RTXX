package com.goodyear.xiot.base.constant;

/**
 * @program xiot_platform
 * @description:
 * @author: fredric
 * @create: 2020/03/03 10:17
 */

public class XiotConstant {

    public static final String DEFAULT_AUTH_URL="http://localhost:7003";
    public static final String DEFAULT_OPEN_URL="http://localhost:7012";
    public static final String DEFAULT_GATEWAY_URL="http://localhost:7009";

    public static final String DICT_VALUE_NOTICE_TYPE_EMAIL="email";//email通知
    public static final String DICT_VALUE_NOTICE_TYPE_SMS="sms";//短信通知

    public static final String DICT_VALUE_NOTICE_SERVICE_PROVIDER_ALIYUN="aliyun";
    public static final String DICT_VALUE_NOTICE_SERVICE_PROVIDER_TENCENT="tencent";
    public static final String DICT_VALUE_NOTICE_SERVICE_PROVIDER_INNER="inner";
    public static final String DiCT_VALUE_NOTICE_SERVICE_PROVIDER_DEFAULT="default";

    public static final Long SERVICE_TIMEOUT=30000L;

    //redis
    public static final String USER_ID_NAME_KEY_PREFIX="xiot-user-idname-prefix";
    //modelDataType
    public static final String DICT_VALUE_MODEL_TIME_LEAST="1";//最新记录
    public static final String DICT_VALUE_MODEL_TIME_LASTDAY="2";//过去1天
    public static final String DICT_VALUE_MODEL_TIME_LAST_THREE_DAY="3";//过去3天
    public static final String DICT_VALUE_MODEL_TIME_LAST_ONE_WEEK="4";//过去1个星期






}
