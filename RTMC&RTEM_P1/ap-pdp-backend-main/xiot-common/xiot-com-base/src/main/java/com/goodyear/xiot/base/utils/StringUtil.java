package com.goodyear.xiot.base.utils;

import org.apache.commons.lang.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @program xiot_platform
 * @description:
 * @author: fredric
 * @create: 2020/03/03 10:30
 */

public class StringUtil {

	public static final String SEPERATOR = String.valueOf((char)29);

	public static String firstToUpper(String str){
		return Character.toUpperCase(str.charAt(0)) + str.substring(1);
	}

	public static String firstToLower(String str){
		return Character.toLowerCase(str.charAt(0)) + str.substring(1);
	}

	public static String hideIdcardLastFourNum(String idCard){
		if((!StringUtils.isBlank(idCard))
				&& (idCard.length() > 4)){
			String newId = idCard.substring(0, (idCard.length() - 4));
			return newId + "****";
		}else{
			return idCard;
		}
	}

	public static String hideTelephoneFourNum(String telephone){
		if(!StringUtils.isBlank(telephone)
				&& telephone.length() == 11){

			String start = telephone.substring(0, 3);
			String end = telephone.substring(7,telephone.length());

			return start + "****" + end;
		}

		return telephone;
	}

	public static boolean isEmpty(String str){
		return str == null || str.trim().length() == 0;
	}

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

	public static <T> List<T> castList(Object obj, Class<T> clazz)
	{
		List<T> result = new ArrayList<T>();
		if(obj instanceof List<?>)
		{
			for (Object o : (List<?>) obj)
			{
				result.add(clazz.cast(o));
			}
			return result;
		}
		return null;
	}
}
