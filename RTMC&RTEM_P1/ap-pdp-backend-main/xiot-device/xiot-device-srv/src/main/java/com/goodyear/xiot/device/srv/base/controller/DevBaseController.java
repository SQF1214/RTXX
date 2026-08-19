package com.goodyear.xiot.device.srv.base.controller;

import com.goodyear.xiot.device.srv.base.dto.UserDomain;
import com.goodyear.xiot.device.srv.config.inspector.BizContext;
import com.goodyear.xiot.base.controller.BaseController;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.exception.ErrorCodeEnum;
import com.goodyear.xiot.device.api.exception.DevErrorCodeEnum;
import com.goodyear.xiot.device.srv.base.dto.UserDomain;
import com.goodyear.xiot.device.srv.config.inspector.BizContext;
import lombok.extern.slf4j.Slf4j;
import org.elasticsearch.ElasticsearchStatusException;
import org.mybatis.spring.MyBatisSystemException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;

import java.sql.SQLIntegrityConstraintViolationException;
import java.util.List;

/**
 * 〈功能概述〉<br>
 *
 * @className: DevBaseController
 * @package: com.goodyear.xiot.device.srv.base.controller
 * @author: fred
 * @date: 2021/11/16 14:23
 */
@Slf4j
@ControllerAdvice
public class DevBaseController extends BaseController {

    protected UserDomain getUserDomain() {
        UserDomain domain = new UserDomain();
        domain.setUserId(BizContext.getUserId());
        domain.setTenantId(BizContext.getTenantId());
        domain.setRoleList(BizContext.getRoleList());
        domain.setGroupList(BizContext.getGroupIdList());
        return domain;
    }

    @ExceptionHandler(MyBatisSystemException.class)
    @ResponseBody
    public R<String> exceptionHandler(MyBatisSystemException ex) {
        log.error("mybatis异常：" + ex.getMessage());
        return new R<>(DevErrorCodeEnum.SQL_EXECUTE_ERROR.getCode(), DevErrorCodeEnum.SQL_EXECUTE_ERROR.getMsg(), null);
    }

    @ExceptionHandler(SQLIntegrityConstraintViolationException.class)
    @ResponseBody
    public R<String> exceptionHandler(SQLIntegrityConstraintViolationException ex) {
        log.error("数据库异常：" + ex.getMessage());
        return new R<>(DevErrorCodeEnum.DATABASE_CONSTRAINT_VIOLATION.getCode(), DevErrorCodeEnum.DATABASE_CONSTRAINT_VIOLATION.getMsg(), null);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseBody
    public R<String> exceptionHandler(MethodArgumentNotValidException ex) {
        log.error("BaseController @Validated约束在参数模型前，校验该模型的字段时发生异常");
        StringBuilder message = new StringBuilder();
        List<FieldError> fieldErrorList = ex.getBindingResult().getFieldErrors();
        for (FieldError fieldError : fieldErrorList) {
            message.append(" | ").append(fieldError.getDefaultMessage());
        }
        R<String> result = new R<>();
        result.setCode(ErrorCodeEnum.SYS_PARAMETER_INVALID.getCode());
        result.setMsg(ErrorCodeEnum.SYS_PARAMETER_INVALID.setMsg("参数不合法" + message).getMsg());
        return result;
    }

    @ExceptionHandler(ElasticsearchStatusException.class)
    @ResponseBody
    public R<String> exceptionHandler(ElasticsearchStatusException ex) {
        log.error("es 结果解析异常：" + ex);
        return new R<>(DevErrorCodeEnum.ES_CONTENT_PARSE.getCode(), DevErrorCodeEnum.ES_CONTENT_PARSE.getMsg(), null);
    }

}
