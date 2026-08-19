package com.goodyear.xiot.base.exception;

public enum ErrorCodeEnum implements BaseErrCodeInterface {

	GERR_00000001("0001", "未知错误"), //通用错误
	GERR_00000002("0002", "参数异常"),



	SMS_SEND_FAILED("3001", "短信发送失败"),
	SMS_INVALID_NUMBER("3002", "无效号码，请确认手机号码是否正确"),
	SMS_BUSINESS_SEND_LIMIT("3003", "触发小时发送限制，请稍后再试"),
	SMS_DAY_SEND_LIMIT("3004", "触发日发送限制，请明日再试"),
	SMS_OUT_OF_SERVICE("3005", "请检查该手机号是否欠费或停机"),
	NOTICE_CONFIG_NOT_FOUND("3006","未找到通知配置"),
	NOTICE_TEMPLATE_NOT_FOUND("3007","未找到通知模板"),
	NOTICE_BINDING_WRONG("3008","模板与配置的通知类型不相同，错误的绑定关系"),
	SMS_TEMPLATE_ILLEGAL("3009","短信模板不合法,建议重新申请模版"),
	SMS_SIGNATURE_ILLEGAL("3010","短信签名不合法,建议重新申请签名"),
	EMAIL_ADDR_ERROR("4001", "邮件发送失败，请检查您的邮件地址"),
	EMAIL_SEND_ERROR("4002", "邮件发送失败，请检查联系管理员"),
	EMAIL_SEND_ERROR_WRONG_ADDR("4003", "邮件发送失败，错误的收件人地址或收件人现在无法收到邮件"),
	EMAIL_SEND_ERROR_AUTH_ERROR("4004","邮件发送失败，请确认配置中的用户名和密码是否正确"),
	EMAIL_SEND_ERROR_WRONG_HOST_OR_PORT("4005","邮件发送失败，请确认配置中的服务器地址或到达端口是否正确"),

	SYS_PARAMETER_INVALID("9980", "参数不合法"),
	SYS_DATA_ERR("9990", "系统数据异常"),
	SYS_ERR("9999", "系统错误"),

	SCENE_CONFIG_NOT_EXIST("10001","动作链不存在"),
	SCENE_NODE_NOT_EXIT("10002","动作链节点不存在"),
	SCENE_START_FAIL("10003","动作链启动失败"),
	SCENE_LINK_SAVE_ERROR("10004","动作链存储失败"),
	SCENE_LINK_HAS_BINDING("10005","动作链被绑定，不能删除"),
	SCENE_LINK_STRATEGY_NOT_EXIT("10006","策略不存在"),
	SCENE_LINK_NOT_ENABLE("10007","动作链未启用"),
	SCENE_LINK_UNABLE_DELETE("10008","请先禁用动作链再删除"),
	SCENE_LINK_UNABLE_UPDATE("10009","请先禁用动作链再修改"),
	SCENE_LINK_ONLY_CREATER_AVAILABLE("10010","只允许创建者操作"),
	SCENE_LINK_LOG_SAVE_ERROR("10011","动作链执行记录保存失败"),
	SCENE_LINK_CREATER_NOT_NULL("10012","动作链创建者为空"),

	SCENE_JOB_SERVICE_DONT_EXIT("10101","任务调度服务不存在"),
	SCENE_JOB_SERVICE_CONNECT_FAIL("10102","任务调度服务连接失败"),
	SCENE_JOB_SERVICE_TASK_DONT_EXITS("10102","任务链不存在"),
	SCENE_JOB_SERVICE_JOB_DONT_EXITS("10103","任务节点不存在"),
	SCENE_JOB_SERVICE_TASK_SAVE_ERROR("10104","任务链存储失败"),
	SCENE_JOB_SERVICE_JOB_SAVE_ERROR("10105","任务链节点存储失败"),
	SCENE_JOB_SERVICE_EXECUTOR_FAIL("10106","任务调度服务出错"),
	SCENE_TASK_UPDATE_FAIL("10107","任务链更新失败"),
	SCENE_TASK_DELETE_FAIL("10108","任务链删除失败"),
	SCENE_TASK_START_FAIL("10109","任务链启动失败"),
	SCENE_TASK_LOG_FAIL("10111","获取任务链日志失败"),
	SCENE_TASK_GET_JOB_FAIL("10112","获取任务链节点失败"),
	SCENE_JOB_SERVICE_CODE_ERROR("10112","任务调度服务处理异常"),

	PARAM_EMPTY("11001","参数不能为空"),



	ACCESS_AGENT_NOT_START("13001", "代理服务不可用"),
	ACCESS_COMPONENT_ALREADY_DEPLOY("13002", "该组件已经部署过"),
	ACCESS_SEND_AGENT_API_FAIL("13003", "调用代理服务接口失败"),
	ACCESS_FILE_PATH_NULL("13004", "文件路径为空"),
	ACCESS_CONF_FILE_NULL("13005", "组件conf文件为空或组件未部署"),
	ACCESS_DELETE_COMPONENT_FAIL("13006", "组件正在运行,删除失败"),
	ACCESS_VERTX_MQTTCLIENT_DISCONNENT_ERROR("13007-01", "网络组件-mqtt client-disconnect-异常"),
	ACCESS_VERTX_MQTTCLIENT_SHUTDOWN_ERROR("13007-02", "网络组件-mqtt client-shutdown-异常"),
	ACCESS_VERTX_MQTTCLIENT_ID_REPETITION("13007-03", "网络组件-mqtt clientId重复"),
	ACCESS_NETWORK_DISABLED("13007-04", "网络组件-已停止"),
	ACCESS_NETWORK_CHANNEL_USING("13007-04", "网络组件-channel-正在启用中"),
	ACCESS_VERTX_UPDATE_FAIL("13007-05", "网络组件启动中，编辑失败"),
	ACCESS_POINT_GETDATA_FAIL("13007-06", "获取点位数据失败，点位设备已停止"),
	ACCESS_DEL_POINT_FAIL("13007-07", "删除点位失败，点位设备正在启动中"),
	//防止编译报错加的
	ACCESS_VERTX_HTTPCLIENT_SHUTDOWN_ERROR("13008-01","网络组件-httpclient-shutdown-异常"),
	ACCESS_VERTX_HTTPSERVER_SHUTDOWN_ERROR("13008-02","网络组件-httpserver-shutdown-异常"),
	ACCESS_VERTX_HTTPSERVER_GETDATA_ERROR("13008-03","网络组件-httpserver-数据解析-异常"),

	ACCESS_VERTX_COAPCLIENT_SHUTDOWN_ERROR("13009-01","网络组件-coapclient-shutdown-异常"),
	ACCESS_VERTX_COAPSERVER_SHUTDOWN_ERROR("13009-02","网络组件-coapserver-shutdown-异常"),
	ACCESS_VERTX_COAPSERVER_GETDATA_ERROR("13009-03","网络组件-coapserver-数据解析-异常"),



	PUBLIC_KEY_DECRYPT("14001","公钥解密失败"),
	PRIVATE_KEY_ENCRYPT("14002","私钥加密失败"),
	DECRYPT_FAIL("14003","加密数据处理失败"),
	ENCRYPT_FAIL("14004","解密数据处理失败"),
	PUBLIC_KEY_ERROR("14005","转换公钥异常"),
	PRIVATE_KEY_ERROR("14006","转换私钥异常");









	private String code;

	private String msg;

	public String msg() {
		return msg;
	}

	public String code() {
		return code;
	}

	ErrorCodeEnum(String code, String msg) {
		this.code = code;
		this.msg = msg;
	}

	public static ErrorCodeEnum getEnum(int code) {
		for (ErrorCodeEnum ele : ErrorCodeEnum.values()) {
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
	public ErrorCodeEnum setCode(String code) {
		this.code = code;
		return this;
	}

	@Override
	public String getMsg() {
		return msg;
	}

	@Override
	public ErrorCodeEnum setMsg(String msg) {
		this.msg = msg;
		return this;
	}
}
