package com.goodyear.xiot.base.utils;

import java.util.UUID;

/**
 * 获取UUID
* @Author: oys
* @Date: 2021/6/15 11:29
*/
public class IdUtils {

	public static String getUuId() {
		return UUID.randomUUID().toString().replace("-","");
	}

	public static void main(String[] args) {
		String uuId = IdUtils.getUuId();
		System.out.println("uuId = " + uuId);
		System.out.println("length = " + uuId.length());
	}
}
