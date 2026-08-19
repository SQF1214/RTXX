package com.goodyear.xiot.oauth.exception;

import com.alibaba.fastjson.JSON;
import com.goodyear.xiot.oauth.api.CommonResult;
import com.goodyear.xiot.oauth.api.ResultCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.oauth2.common.exceptions.InvalidTokenException;
import org.springframework.security.oauth2.common.exceptions.OAuth2Exception;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;


/**
 * 全局处理Oauth2抛出的异常
 */
@Slf4j
@ControllerAdvice
public class Oauth2ExceptionHandler {
  @ResponseBody
  @ExceptionHandler(value = OAuth2Exception.class)
  public CommonResult<String> handleOauth2(OAuth2Exception e) {
    CommonResult<String> result;

    if (e instanceof InvalidTokenException){
      result = CommonResult.failed(ResultCode.REFRESH_TOKEN_FAILED);
    }else {
      result = CommonResult.failed(e.getMessage());
    }

    log.info("返回数据：" + JSON.toJSONString(result));
    return result;
  }
}
