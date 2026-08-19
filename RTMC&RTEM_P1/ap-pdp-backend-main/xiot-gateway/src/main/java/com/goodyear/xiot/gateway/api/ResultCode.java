package com.goodyear.xiot.gateway.api;

/**
 * 一些常用API操作码
 **/
public enum ResultCode implements IErrorCode {
  SUCCESS(200, "操作成功"),
  FAILED(500, "操作失败"),
  VALIDATE_FAILED(404, "参数检验失败"),
  UNAUTHORIZED(401, "暂未登录或token已经过期"),
  FORBIDDEN(403, "没有相关权限"),
  LIMITED(402, "访问频率过高，请稍后重试");
  private final long code;
  private final String msg;

  ResultCode(long code, String msg) {
    this.code = code;
    this.msg = msg;
  }

  @Override
  public long getCode() {
    return code;
  }

  @Override
  public String getMsg() {
    return msg;
  }
}
