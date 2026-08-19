package com.goodyear.xiot.base.controller;

import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.base.exception.ErrorCodeEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;
import org.springframework.validation.FieldError;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.validation.ConstraintViolation;
import javax.validation.ConstraintViolationException;
import java.util.List;

/**
 * @program xiot_platform
 * @description:
 * @author: fredric
 * @create: 2020/03/03 10:26
 */
@Slf4j
@Validated
//@GlobalTransactional(rollbackFor = Exception.class)
public class BaseController {

    void checkParameter(String name, String param) throws BusinessException {
        if (StringUtils.isEmpty(param)) {
            log.error("param: " + name + " is empty!");
            throw new BusinessException(ErrorCodeEnum.GERR_00000002);
        }
    }

    void checkArrayParameter(String name, String[] params) throws BusinessException {
        if (params == null || params.length == 0) {
            throw new BusinessException(ErrorCodeEnum.GERR_00000002);
        } else {
            for (String param : params) {
                checkParameter(name, param);
            }
        }
    }

    @ExceptionHandler(Exception.class)
    @ResponseBody
    public R exceptionHandler(Exception ex) throws Exception {
        R<Object> result = new R<>();
        StringBuffer message = new StringBuffer("");

        if (ex instanceof BusinessException) {//自定义异常

            String errcode = ((BusinessException) ex).getErrCode().getCode();
            String errmsg = ((BusinessException) ex).getErrCode().getMsg();

            result.setCode(errcode);
            result.setMsg(errmsg);

        } else if (ex instanceof IllegalArgumentException) {
            result.setCode(ErrorCodeEnum.GERR_00000002.getCode());
            result.setMsg(ex.getMessage());

        } else if (ex instanceof ConstraintViolationException) {//@Validated约束在类上，直接校验接口的参数

            log.error("BaseController @Validated约束在类上，直接校验接口的参数时异常");

            ConstraintViolationException cvExceptionex = (ConstraintViolationException) ex;

            String propertyPath = "";
            for (ConstraintViolation constraintViolation : cvExceptionex.getConstraintViolations()) {
                propertyPath = constraintViolation.getPropertyPath().toString();
                message.append(" | ").append(propertyPath.substring(propertyPath.indexOf(".") + 1) + constraintViolation.getMessage());
            }

            result.setCode(ErrorCodeEnum.SYS_PARAMETER_INVALID.getCode());
            result.setMsg(ErrorCodeEnum.SYS_PARAMETER_INVALID.setMsg("参数不合法" + message).getMsg());

        } else if (ex instanceof MethodArgumentNotValidException) {//@Validated约束在参数模型前，校验该模型的字段时发生异常

            log.error("BaseController @Validated约束在参数模型前，校验该模型的字段时发生异常");

            MethodArgumentNotValidException manvExceptionex = (MethodArgumentNotValidException) ex;

            List<FieldError> fieldErrorList = manvExceptionex.getBindingResult().getFieldErrors();
            for (FieldError fieldError : fieldErrorList) {
                message.append(" | ").append(fieldError.getField() + " " + fieldError.getDefaultMessage());
            }

            result.setCode(ErrorCodeEnum.SYS_PARAMETER_INVALID.getCode());
            result.setMsg(ErrorCodeEnum.SYS_PARAMETER_INVALID.setMsg("参数不合法" + message).getMsg());

        } else if (ex instanceof MissingServletRequestParameterException) {
            log.error("参数没有传递:" + ex.getLocalizedMessage());
            result.setCode(ErrorCodeEnum.SYS_PARAMETER_INVALID.getCode());
            result.setMsg(ex.getLocalizedMessage());
        } else {//未知异常，统一返回系统错误

            int length = ex.getStackTrace().length < 15 ? ex.getStackTrace().length : 15;

            if (length > 0) {
                message.append(ex.getMessage()).append("\n");
                for (int i = 0; i < length; i++) {
                    message.append("\t").append(ex.getStackTrace()[i]).append("\n");
                }
            } else {
                message.append(ex.getMessage());
            }

            log.error("BaseController 捕捉到未知异常: " + message);
            result.setCode(ErrorCodeEnum.SYS_ERR.getCode());
            result.setMsg(ErrorCodeEnum.SYS_ERR.getMsg() + ":" + ex.getMessage());
        }

        log.error("BaseClient exceptionHandler code: " + result.getCode());
        log.error("BaseClient exceptionHandler msg: " + result.getMsg());
        return result;
    }

}

