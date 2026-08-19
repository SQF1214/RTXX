package com.goodyear.xiot.device.api.model.constant;

/**
 * @author: 余卫青
 * @version: 1.0.0
 * @date: 2021/12/29 10:11
 **/
public interface DeviceConstant {

    /**
     * 删除状态：未删除
     */
    String NOT_DELETE = "0";
    /**
     * 删除状态：已删除
     */
    String IS_DELETE = "1";
    /**
     * 是否标准：是
     */
    String IS_STANDARD = "1";
    /**
     * 是否标准：不是
     */
    String IS_NOT_STANDARD = "0";

    /**
     * 已激活
     */
    String IS_ENABLED = "1";
    /**
     * 未激活
     */
    String NOT_ENABLED = "0";
    /**
     * 是否在线：在线
     */
    String ONLINE = "1";
    /**
     * 是否在线：离线
     */
    String OFFLINE = "2";

    String ALARM = "3";
    /**
     * 节点类型：直连设备
     */
    int DIRECT_LINK_DEVICE = 0;
    /**
     * 节点类型：网关设备
     */
    int GATEWAY_DEVICE = 1;
    /**
     * 节点类型：网关子设备
     */
    int GATEWAY_CHILDREN_DEVICE = 2;
    /**
     * 联网类型：mqtt
     */
    int MQTT_NETWORK_TYPE = 0;
    /**
     * 联网类型：tcp
     */
    int TCP_NETWORK_TYPE = 1;
    /**
     * 联网类型：udp
     */
    int UDP_NETWORK_TYPE = 2;
    /**
     * 联网类型：http
     */
    int HTTP_NETWORK_TYPE = 3;
    /**
     * 联网类型：其他
     */
    int ANOTHER_NETWORK_TYPE = 4;
    /**
     * mqtt密码验证类型：一型一密
     */
    int MQTT_VERIFY_TYPE_BY_PROD = 0;
    /**
     * mqtt密码验证类型：一机一密
     */
    int MQTT_VERIFY_TYPE_BY_DEV = 1;

    /**
     * mqtt 密码验证类型：无需验证
     */
    int MQTT_VERIFY_TYPE_BY_NONE = 2;

    /**
     * 时序数据存储规则：列式存储
     */
    String COLUMN_STORE_POLICY = "default-column";
    /**
     * 时序数据存储规则：行式存储
     */
    String ROW_STORE_POLICY = "default-row";

    String DEFAULT_STORE_POLICY = ROW_STORE_POLICY;
    /**
     * 产品品类最顶级的父级节点id
     */
    Long ROOT_PROD_TYPE = 0L;

    /**
     * 设备服务调用状态：未完成
     */
    Integer SERVICE_LOG_NOT_COMPLETE_TYPE = 1;
    /**
     * 设备服务调用状态：正常完成
     */
    Integer SERVICE_LOG_NORMAL_COMPLETE_TYPE = 2;
    /**
     * 设备服务调用状态：一场完成
     */
    Integer SERVICE_LOG_ERROR_COMPLETE_TYPE = 3;

    /**
     * 设备服务srvType：  远程服务手动下发
     */
    Integer SERVICE_SRV_TYPE_BY_USER = 1;
    /**
     * 设备服务srvType：  手动校时
     */
    Integer SERVICE_SRV_TYPE_BY_TIME = 2;
    /**
     * 设备服务srvType：  汛期下发
     */
    Integer SERVICE_SRV_TYPE_BY_FX = 3;


}
