package com.goodyear.xiot.system.srv.web.frontend.base.controller;

import com.aliyuncs.exceptions.ClientException;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.base.controller.BaseController;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.base.utils.BeanCopyUtil;
import com.goodyear.xiot.system.api.model.constant.SystemErrorCodeEnum;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
//import org.apache.shiro.authc.IncorrectCredentialsException;
//import org.apache.shiro.authc.LockedAccountException;
//import org.apache.shiro.authc.UnknownAccountException;
//import org.apache.shiro.authz.UnauthenticatedException;
//import org.apache.shiro.authz.UnauthorizedException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.util.List;
import java.util.function.Supplier;

/**
 * @program: xiot_platform
 * @description: admin基础类
 * @author: hcy
 * @create: 2020-03-19 12:28
 */
@Slf4j
public class SystemBaseController extends BaseController {
    @Data
    public static class AdminBaseException extends RuntimeException{
        private R r;

        public AdminBaseException(R r) {
            this.r = r;
        }
    }

//    @ExceptionHandler(Exception.class)
//    @Override
//    public R exceptionHandler(Exception ex) throws Exception {
//        if (ex instanceof UnauthenticatedException){
//            return super.exceptionHandler(new BusinessException(SystemErrorCodeEnum.SYS_ERR));
//        }else if(ex instanceof UnauthorizedException){
//            return super.exceptionHandler(new BusinessException(SystemErrorCodeEnum.SYSTEM_USER_NOPERMS));
//        }else if(ex instanceof AdminBaseException){
//            return ((AdminBaseException) ex).getR();
//        }else if(ex instanceof LockedAccountException || ex instanceof UnknownAccountException || ex instanceof IncorrectCredentialsException){
//            R r=new R();
//            r.setCode(R.FAIL);
//            r.setMsg(ex.getMessage());
//            return r;
//        }else if(ex instanceof RuntimeException && ex.getCause() instanceof ClientException){
//            String message=ex.getLocalizedMessage();
//            message=message.replace("com.netflix.client.ClientException: Load balancer does not have available server for client: ","");
//            message=message.trim();
//            R r=new R();
//            r.setCode(R.FAIL);
//            r.setMsg(message+"服务调用失败");
//            return r;
//        }else if(ex instanceof HttpMessageNotReadableException){
//            R r=new R();
//            r.setCode(R.FAIL);
//            r.setMsg("参数错误");
//            return r;
//        }
//        else{
//            return super.exceptionHandler(ex);
//        }
//    }

    public  void throwParamException(){
        throw  new BusinessException(SystemErrorCodeEnum.SYS_PARAM_ERROR);
    }

    public  void throwAdminException(){
        throw  new BusinessException(SystemErrorCodeEnum.UPDATE_ADMIN_ERROR);
    }

    public  void throwDeleteAdminRoleException(){
        throw  new BusinessException(SystemErrorCodeEnum.DELETE_ADMIN_ROLE_ERROR);
    }
    public  void throwDeviceDuplicateException(){
        throw  new BusinessException(SystemErrorCodeEnum.USERGROUP_DEVICE_DUPLICATE_ERROR);
    }
    public  void throwUserDuplicateException(){
        throw  new BusinessException(SystemErrorCodeEnum.USERGROUP_USER_DUPLICATE_ERROR);
    }
//    public void callServiceSuccess(R r){
//        if (!r.getCode().equals(R.SUCCESS)){
//            log.error("调用服务失败:"+r.getMsg());
//            throw new BusinessException(SystemErrorCodeEnum.SYS_SERVICE_ERROR);
//        }
//    }

    public static void callServiceSuccess(R r){
        if (r==null){
            log.error("服务返回了null");
            throw new AdminBaseException(serviceReutrnNullR());
        }else if(!r.getCode().equals(R.SUCCESS)){
            throw new AdminBaseException(r);
        }
    }

    public static boolean callServiceSuccessWithNotThrow(R r){
        if (r==null){ return false;}
        if (!r.getCode().equals(R.SUCCESS)){
            log.error("调用服务失败:"+r.getMsg());
            return false;
        }
        return true;
    }
    public static Page checkPage(Long current, Long size){
        if (current==null || size==null  || current<0 || size<1){
            return new Page(0,Integer.MAX_VALUE);
        }else{
            return new Page(current,size);
        }
    }

    //适用于大部分场景的方法。免得每个类都写。徒增垃圾代码
    public void numberCheck(Number number, int min, String message){
        if (number ==null) {
            throwParamException();
        }
        if (number.intValue()<min){ // NOSONAR
            throwParamException();
        }
    }
    private static R serviceReutrnNullR(){
        R r=new R();
        r.setCode(R.FAIL);
        r.setMsg("服务调用返回了null");
        return r;
    }

    public static R successRWithData(Object data){
        R r=new R();
        r.setCode(R.SUCCESS);
        r.setData(data);
        return r;
    }

    public static <S, T> Page<T> copyPage(Page<S> sources, Supplier<T> target) {
        Page<T> resultPage=new Page<>();
        BeanCopyUtil.copyProperties(sources,resultPage);
        List<T> targetRecords= BeanCopyUtil.copyListProperties(resultPage.getRecords(),target);
        resultPage.setRecords(targetRecords);
        return resultPage;
    }

    public static <S, T> T copyObject(S sources, Supplier<T> target) {
        T t = target.get();
        BeanCopyUtil.copyProperties(sources,t);
        return t;
    }

    public static <S, T> List<T> copyList(List<S> sources, Supplier<T> target) {
        List<T> targetRecords= BeanCopyUtil.copyListProperties(sources,target);
        return targetRecords;
    }

}
