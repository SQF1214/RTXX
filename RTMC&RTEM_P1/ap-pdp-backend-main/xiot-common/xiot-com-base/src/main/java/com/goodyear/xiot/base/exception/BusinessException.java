package com.goodyear.xiot.base.exception;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;

/**
 * @program xiot_platform
 * @description:
 * @author: fredric
 * @create: 2020/03/03 10:21
 */
@Slf4j
@Data
public class BusinessException extends RuntimeException{

	private BaseErrCodeInterface errCode;

	public BusinessException() {
		super();
	}

	public BusinessException(BaseErrCodeInterface obj){
		super(obj.toString());
		this.errCode = obj;
	}

	public BaseErrCodeInterface getErrCode() {
		return errCode;
	}

	public void setErrCode(BaseErrCodeInterface errCode) {
		this.errCode = errCode;
	}
}
