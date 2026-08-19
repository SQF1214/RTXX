package com.goodyear.xiot.system.srv.web.frontend.base.utils;

/**
 * @program: xiot_platform
 * @description:
 * @author: hcy
 * @create: 2020-10-21 17:21
 */
public class StringUtil {
    public static String appendPathCompent(String str1,String str2){

        if (str1.endsWith("/") && str2.startsWith("/")){
            return  str1+str2.substring(1);
        }else{
            return str1+str2;
        }
    }

    public static String getDir(String path){
        if (path==null){
            return null;
        }
        String[] compents=path.split("/");
        //不存在就直接分割
        if (compents.length==1){
            return "";
        }
        String result="";
        for (int i=0;i<compents.length-1;i++){
            result+=compents[i]+"/";
        }
        return result;
    }
    public static String getFileName(String path){
        String[] compents=path.split("/");
        //不存在就直接分割
        if (compents.length==1){
            return path;
        }
        return compents[compents.length-1];
    }

    public static void main(String[] args) {
        String filePath="ttt.txt";
        System.out.println(getDir(filePath));
        System.out.println(getFileName(filePath));
    }

}
