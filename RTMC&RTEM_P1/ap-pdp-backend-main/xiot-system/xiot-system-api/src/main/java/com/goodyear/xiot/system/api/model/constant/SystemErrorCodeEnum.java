package com.goodyear.xiot.system.api.model.constant;

import com.goodyear.xiot.base.exception.BaseErrCodeInterface;

/**
 * @version: V1.0
 * @author: Fredric
 * @className: SystemErrorCodeEnum
 * @packageName: com.goodyear.xiot.admin.common
 * @description: admin 后台错误码
 * @data: 2020/3/22 10:55 上午
 **/
public enum SystemErrorCodeEnum implements BaseErrCodeInterface {
    success("0000", "成功"),

    //设备,产品错误码
    DEVICE_GROUP_PARENTNOTEXISTS("1001","父分组不存在"),
    DEVICE_GROUP_HAVEDEVICE("1002","分组中还存在设备"),
    DEVICE_GROUP_HAVESUB("1003","分组还下存在子分组"),
    DEVICE_GROUP_OWNERNOTEXISTS("1004","分组持有者不存在"),
    DEVICE_IMPORT_ERRORPRODUCTTYPE("1005","数据中产品类型不存在"),
    DEVICE_IMPORT_ERRORMOBILE("1006","找不到该手机号的用户"),
    DEVICE_DEVICE_NOT_EXISTS("1007","设备不存在"),
    DEVICE_DEVICE_OPENTSDB_ERROR("1008","opentsdb读取出错"),
    PRODUCT_HAVE_CHAIN("1011","该产品还有联动配置，不能修改物模型"),
    PRODUCT_MODEL_NAME_INVALID("1012","物模型名称不正确"),
    REMARK_LENGTH_CHECK("1013","备注字数超出60字限制，请删减"),
    DEVICE_GROUP_OVER_LEVEL("1014","设备分组不能超过三级"),
    //工单
    WORKFLOW_DEFINE_NAME_EXISTS("2001","流程名重复"),
    //告警
    ALARM_CONFIG_NOT_EXITS("3001","告警配置不存在"),
    ALARM_CONFIG_IS_ACTIVE("3002","告警配置已经激活"),



    //权限项模块错误码
    SYSTEM_MENU_DUPLICATENAME("4001", "权限项名称重复"),
    SYSTEM_MENU_PARENTERR("4002", "存在子权限项"),
    SYSTEM_MENU_TYPEERR("4003", "权限类型错误"),
    SYSTEM_MENU_UPDATE_WITHOUT_ID("4004", "缺少数据主键"),
    SYSTEM_MENU_PARENTNOTEXISTS("4005", "父菜单不存在"),
    //用户模块错误码
    SYSTEM_USER_NOTLOGIN("5000","未登录"),
    SYSTEM_USER_LOGINTIMEOUT("5001","登录超时"),
    SYSTEM_USER_NOPERMS("5002","没有权限"),
    SYSTEM_USER_DUPLINAME("5003","用户名已被占用，请输入正确的邮箱地址"),
    SYSTEM_USER_NOTEXISTS("5004","用户不存在"),
    SYSTEM_USER_MOBILE_NOTEXISTS("5005","该用户没有手机号"),
    SYSTEM_USER_DISABLE_SELF("5006","不能禁用自己"),
    SYSTEM_USER_LOCKED("5007","用户被禁用"),
    SYSTEM_USER_NO_RULE("5008","该用户没有角色信息"),
    SYSTEM_USER_DUP_MOBILE("5009","该手机号已存在"),
    SYSTEM_USER_MUST_HAVE_MOBILE("5010","用户手机号不能为空"),
    SYSTEM_USER_NO_PLATFORM_INFO("5011","该用户没有到平台开户"),
    SYSTEM_USER_MOBILE_EXISTS("5012","手机号已被占用，请尝试其他手机号"),
    SYSTEM_USER_MAIL_EXISTS("5013","邮箱已被占用，请尝试其他邮箱"),
    //租户模块错误码
    SYSTEM_TENANT_DISABLE_DELETE("5100","默认租户admin不允许删除"),
    //部门模块错误码
    SYSTEM_DP_NOPARENT("13001","父部门不存在"),
    SYSTEM_DP_USERHAVE("13002","该部门下还有用户"),
    SYSTEM_DP_DELETE_IS_NOT_ALLOWE("13003","根部门不允许删除"),
    //黑名单错误码
    SYSTEM_BLACKLIST_DUPLI("7001","IP已存在"),
    SYSTEM_BLACKLIST_ISBLACK("7002","该IP在黑名单内"),
    SYSTEM_BLACKLIST_TOOMUCH("7003","访问太频繁"),
    //角色错误码
    SYSTEM_ROLE_HAVEUSER("8001","该角色已被用户绑定，不允许删除"),
    SYSTEM_ROLE_UPDATE_IS_NOT_ALLOWE("8002","不允许修改默认用户的角色"),

    //字典错误码
    SYSTEM_DICT_DUP("9001","字典项重复"),
    LINK_NODE_PARAM_ERROR("9002","动作链节点参数错误"),
    //流程
    SYSTEM_PROGRESS_HAVE_INSTANCE("10000","该流程有正在进行的工单"),


    //角色配置模块错误码
    SYSTEM_ROLE_DUPLICATENAME("11001", "角色编码重复"),
    SYSTEM_ROLE_DELTE_USERERR("11002", "当前角色绑定用户，不允许删除"),
    SYSTEM_ROLE_UPDATE_WITHOUT_ID("11003", "缺少数据主键"),
    SYSTEM_ROLE_NO_MENU("11004", "角色没有菜单信息"),
    SYSTEM_ROLE_NOT_ALLOWED("11005", "超级管理员角色不允许改动"),
    SYSTEM_ROLE_EXISTED("11006", "角色编码不能为'tenant'"),
    SYSTEM_ROLE_WRONG_FORMAT("11007", "角色编码只能为字母或数字"),
    //用户组相关
    SYSTEM_USERGROUP_DUP_NAME("12001", "用户组名称重复"),
    SYSTEM_USERGROUP_HAVE_USER("12002", "用户组下还有用户"),
    SYSTEM_USERGROUP_HAVE_DEVICE("12003", "用户组下还有设备"),

    //订阅相关
    SUBSCRIBE_APP_NAME_DUP("13001","应用名称重复"),
    SUBSCRIBE_APP_NOT_EMPTY("13002","应用包含订阅"),
    SUBSCRIBE_NAME_DUP("13003","订阅名称重复"),
    SUBSCRIBE_APP_MQTT_ERROR("13004","创建MQTT账号失败"),
    SUBSCRIBE_APP_NOT_EXISTS("13005","应用不存在"),
    SUBSCRIBE_APP_MQTT_EXISTS("13006","账号已存在"),
    SUBSCRIBE_NOT_EXISTS("13007","订阅不存在"),
    SUBSCRIBE_NOT_MQTT_ACCOUNT("13008","订阅所属应用没有MQTT账号"),
    SUBSCRIBE_IS_ACTIVE("13009","请先禁用订阅"),
    SUBSCRIBE_HAVE_DEVICE("13010","订阅包含设备"),

    KNOWLEDGE_ID_NOT_EXIT("14001","知识库ID不存在"),

    SYS_ILLEGAL_OPERATION("9990","非法操作"),
    SYS_API_VALIDERROR("9993","应用验证失败"),
    SYS_API_KEYERROR("9994","appKey验证失败"),
    SYS_SERVICE_ERROR("9995","服务调用错误"),
    SYS_PARAM_ERROR("9996","参数错误"),
    SYS_DB_NOTEXIT ("9997", "数据不存在"),
    SYS_DB_UPDATE_ERR ("9998", "数据库操作失败"),
    SYS_ERR("9999", "系统错误"),
    DELETE_ADMIN_ROLE_ERROR("10001","平台管理员角色不允许删除"),
    USERGROUP_USER_DUPLICATE_ERROR("10002","用户已存在"),
    USERGROUP_DEVICE_DUPLICATE_ERROR("10003","设备已存在"),
    UPDATE_ADMIN_ERROR("10000","管理员用户不允许修改"),
    FROM_ERROR("10001","一个父节点不允许指向两个子节点"),


    TEST("88888","测试回滚");


    private String code;

    private String msg;

    public String msg() {
        return msg;
    }

    public String code() {
        return code;
    }

    SystemErrorCodeEnum(String code, String msg) {
        this.code = code;
        this.msg = msg;
    }

    public static SystemErrorCodeEnum getEnum(int code) {
        for (SystemErrorCodeEnum ele : SystemErrorCodeEnum.values()) {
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
    public SystemErrorCodeEnum setCode(String code) {
        this.code = code;
        return this;
    }

    @Override
    public String getMsg() {
        return msg;
    }

    @Override
    public SystemErrorCodeEnum setMsg(String msg) {
        this.msg = msg;
        return this;
    }
}
