package com.goodyear.xiot.base.controller;

import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.base.exception.ErrorCodeEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.FieldError;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.validation.ConstraintViolation;
import javax.validation.ConstraintViolationException;
import java.util.List;

/**
 * @description: 所有微服务的client都需要继承此类，此类会特殊处理自定义异常和参数校验异常，
 * 				 另外会将未知异常直接抛出，交给springcloud做熔断降级处理
 * @author: 肖扬
 * @create: 2019/08/19 15:51
 */
@Slf4j
@Validated
//@GlobalTransactional(rollbackFor = Exception.class)
public class BaseClient {

	@ExceptionHandler(Exception.class)
	@ResponseBody
	public R exceptionHandler(Exception ex) throws Exception {

		R<Object> result = new R<>();
		StringBuffer message = new StringBuffer("");

		if(ex instanceof BusinessException) {//自定义异常

			String errcode = ((BusinessException) ex).getErrCode().getCode();
			String errmsg  = ((BusinessException) ex).getErrCode().getMsg();

			result.setCode(errcode);
			result.setMsg(errmsg);

		}else if (ex instanceof ConstraintViolationException) {//@Validated约束在类上，直接校验接口的参数

			log.error("BaseClient @Validated约束在类上，直接校验接口的参数时异常");

			ConstraintViolationException cvExceptionex = (ConstraintViolationException) ex;

			String propertyPath = "";
			for (ConstraintViolation constraintViolation : cvExceptionex.getConstraintViolations()) {
				propertyPath = constraintViolation.getPropertyPath().toString();
				message.append(" | ").append(propertyPath.substring(propertyPath.indexOf(".") + 1) + constraintViolation.getMessage());
			}

			result.setCode(ErrorCodeEnum.SYS_PARAMETER_INVALID.getCode());
			result.setMsg(ErrorCodeEnum.SYS_PARAMETER_INVALID.setMsg("参数不合法" + message).getMsg());

		} else if (ex instanceof MethodArgumentNotValidException) {//@Validated约束在参数模型前，校验该模型的字段时发生异常

			log.error("BaseClient @Validated约束在参数模型前，校验该模型的字段时发生异常");

			MethodArgumentNotValidException manvExceptionex = (MethodArgumentNotValidException) ex;

			List<FieldError> fieldErrorList = manvExceptionex.getBindingResult().getFieldErrors();
			for(FieldError fieldError : fieldErrorList){
				message.append(" | ").append(fieldError.getField() + " " + fieldError.getDefaultMessage());
			}

			result.setCode(ErrorCodeEnum.SYS_PARAMETER_INVALID.getCode());
			result.setMsg(ErrorCodeEnum.SYS_PARAMETER_INVALID.setMsg("参数不合法" + message).getMsg());

		} else{//未知异常，直接抛出

			int length = ex.getStackTrace().length < 15 ? ex.getStackTrace().length : 15;

			if(length > 0){
				message.append(ex.getMessage()).append("\n");
				for(int i = 0; i < length; i++){
					message.append("\t").append(ex.getStackTrace()[i]).append("\n");
				}
			}else{
				message.append(ex.getMessage());
			}
			log.error("BaseClient 捕捉到未知异常: " + message.toString());
			throw ex;
		}

		log.error("BaseClient exceptionHandler code: " + result.getCode());
		log.error("BaseClient exceptionHandler msg: "  + result.getMsg());

		return result;
	}
}
