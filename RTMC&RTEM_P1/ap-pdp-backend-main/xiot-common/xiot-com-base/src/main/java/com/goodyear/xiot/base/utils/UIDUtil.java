package com.goodyear.xiot.base.utils;

import java.util.Date;

/**
 * @program xiot_platform
 * @description:
 * @author: fredric
 * @create: 2020/03/03 10:30
 */

public class UIDUtil {

	private static Date date = new Date();
	private static StringBuilder buf = new StringBuilder();
	private static int seq = 0;
	private static final int ROTATION = 99999;

	public static synchronized long getUUid(){
		if (seq > ROTATION) seq = 0;
		buf.delete(0, buf.length());
		date.setTime(System.currentTimeMillis());
		String str = String.format("%1$tY%1$tm%1$td%1$tk%1$tM%1$tS%2$05d", date, seq++);
		return Long.parseLong(str);
	}
}
