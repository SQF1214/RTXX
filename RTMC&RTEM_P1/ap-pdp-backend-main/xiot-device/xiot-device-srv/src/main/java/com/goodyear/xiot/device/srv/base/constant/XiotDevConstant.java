package com.goodyear.xiot.device.srv.base.constant;

/**
 * 〈功能概述〉<br>
 *
 * @className: XiotDevConstant
 * @package: com.goodyear.xiot.device.srv.constant
 * @author: fred
 * @date: 2021/12/11 14:56
 */
public class XiotDevConstant {

    //1. xiot_dev_perms 中常量定义
    public static final String DEV_PERM_TYPE_USER = "user";
    public static final String DEV_PERM_TYPE_USERGROUP = "user_group";
    public static final String DEV_PERM_TYPE_PRODUCT = "product";
    public static final String DEV_PERM_TYPE_DEVICE = "device";
    public static final String DEV_PERM_TYPE_REGION = "region";
    public static final String EMPTY = "";


    //influxdb rf3c格式转换成标准时间的pattern
    public static final String INFLUXDB_TIME_PATTERNS = "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'";


    /**
     * InfluxDb存储策略下 数据库分库命名规则
     *
     * @param tenantId
     * @return
     */
    public static String getInfluxdbDbName(String tenantId) {
        return "tenant_{tenantId}".replace("{tenantId}", tenantId);
    }

    /**
     * InfluxDb存储策略下 数据库属性存储命名规则
     *
     * @param productNo
     * @return
     */
    public static String getInfluxdbPropMeasurement(String productNo) {
        return "property_{productNo}".replace("{productNo}", productNo);
    }

    /**
     * InfluxDb存储策略下 数据库事件存储命名规则
     *
     * @param productNo
     * @return
     */

    public static String getInfluxdbEventMeasurement(String productNo, String eventSign) {
        return "event_{productNo}_{eventSign}".replace("{productNo}", productNo).replace("{eventSign}", eventSign);
    }

    /**
     * redis中存储物模型
     *
     * @param tenantId
     * @param productNo
     * @return
     */
    public static String getRedisProdModel(String tenantId, String productNo) {
        return "metadata:{tenantId}:{productNo}".replace("{tenantId}", tenantId).replace("{productNo}", productNo);
    }

    /**
     * Redis里存储设备实时数据
     *
     * @param tenantId
     * @param devNo
     * @return
     */
    public static String getRedisDevicePropData(String tenantId, String prodNo, String devNo) {
        return "{tenantId}:{prodNo}:{devNo}".replace("{tenantId}", tenantId).replace("{prodNo}", prodNo).replace("{devNo}", devNo);
    }

    /**
     * redis里面存储设备影子
     *
     * @param tenantId
     * @param devNo
     * @return
     */
    public static String getDeviceShadowData(String tenantId, String devNo) {
        return "shadow:{tenantId}:{devNo}".replace("{tenantId}", tenantId).replace("{devNo}", devNo);
    }

    /**
     * redis 里面存储设备最后一次上报数据的时间
     *
     * @param tenantId
     * @param devNo
     * @return
     */
    public static String getDeviceLastLoginTime(String tenantId, String devNo) {
        return "lastLoginTime:{tenantId}:{devNo}".replace("{tenantId}", tenantId).replace("{devNo}", devNo);
    }

    /**
     * redis里设备心跳检测时间
     *
     * @param tenantId
     * @param devNo
     * @return
     */
    public static String getDeviceHeartTime(String tenantId, String devNo) {
        return "heartTime:{tenantId}:{devNo}".replace("{tenantId}", tenantId).replace("{devNo}", devNo);
    }

    public static String getDeviceStateUpdateTopic(String tenantId, String devNo) {
        return "state-update-{tenantId}-{devNo}".replace("{tenantId}", tenantId).replace("{devNo}", devNo);
    }

    public static String getFxStatus(String tenantId) {
        return tenantId + ":FxStatus";
    }
}
