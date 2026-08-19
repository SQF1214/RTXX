package com.goodyear.xiot.system.srv.web.frontend.base.utils;

import com.alibaba.fastjson.JSON;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.exception.ErrorCodeEnum;
import com.goodyear.xiot.system.api.model.constant.SystemErrorCodeEnum;

import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;

/**
 * @program: xiot_platform
 * @description: 快速生成R
 * @author: hcy
 * @create: 2020-03-17 18:55
 */
public class RUtils<T> {




    public enum OperaType {
        insert{
        public String successMsg(){
            return "添加成功";
        }
        public String errorMsg(){
            return "添加失败";
        }
    },update{
        public String successMsg(){
            return "更新成功";
        }
        public String errorMsg(){
            return "更新失败";
        }
    },delete{
           public String successMsg(){
               return "删除成功";
           }
           public String errorMsg(){
               return "删除失败";
           }
    },execute{
        public String successMsg(){
            return "处理成功";
        }
        public String errorMsg(){
            return "处理失败";
        }
    };
        public abstract String successMsg();
        public abstract String errorMsg();

    }

    private static R RFromEnum(ErrorCodeEnum errorCodeEnum){
        R r=new R();
        r.setCode(errorCodeEnum.getCode());
        r.setMsg(errorCodeEnum.getMsg());
        return r;
    }

    public static void writeResponse(ServletResponse response, R r) throws IOException {
        HttpServletResponse httpServletResponse = (HttpServletResponse) response;
        httpServletResponse.setStatus(200);
        httpServletResponse.setContentType("application/json;charset=utf-8");

        PrintWriter out = httpServletResponse.getWriter();
        out.write(JSON.toJSONString(r));
        out.println();
        out.flush();
        out.close();

    }

    public static void writeResponse(ServletResponse response, SystemErrorCodeEnum codeEnum) throws IOException {
        HttpServletResponse httpServletResponse = (HttpServletResponse) response;
        httpServletResponse.setStatus(200);
        httpServletResponse.setContentType("application/json;charset=utf-8");

        PrintWriter out = httpServletResponse.getWriter();
        R r=new R();
        r.setCode(codeEnum.getCode());
        r.setMsg(codeEnum.getMsg());
        out.write(JSON.toJSONString(r));
        out.println();
        out.flush();
        out.close();

    }
    public static R notLogin() {
        R r=new R();
        SystemErrorCodeEnum errorCodeEnum= SystemErrorCodeEnum.SYSTEM_USER_NOTLOGIN;
        r.setCode(errorCodeEnum.getCode());
        r.setMsg(errorCodeEnum.getMsg());

        return r;

    }

    public static R timeout() {
        R r=new R();
        SystemErrorCodeEnum errorCodeEnum= SystemErrorCodeEnum.SYSTEM_USER_LOGINTIMEOUT;
        r.setCode(errorCodeEnum.getCode());
        r.setMsg(errorCodeEnum.getMsg());

        return r;
    }

     public  static<T> R<T> checkResults(int result, String successMsg, String errorMsg, T data){
        R<T> r=new R();
        if (result>0){
            r.setCode(R.SUCCESS);
            r.setMsg(successMsg);
        }else {
            r.setCode(R.FAIL);
            r.setMsg(errorMsg);
        }
        if (null!=data){
            r.setData(data);
        }
        return r;
    }

    public static<T> R<T> checkResults(int result, OperaType operaType){
        return checkResults(result, operaType,null);
    }
    public static<T> R<T> checkResults(Boolean result, OperaType operaType){
       if (result==true){
           return checkResults(1, operaType,null);
       }else{
           return checkResults(0, operaType,null);
       }

    }
    public static<T> R<T> checkResults(int result, OperaType operaType, T data){
        return checkResults(result, operaType.successMsg(), operaType.errorMsg(),data);
    }

    public  static<T> R<T> checkResults(int result, String successMsg, String errorMsg){
        return checkResults(result,successMsg,errorMsg,null);
    }

}