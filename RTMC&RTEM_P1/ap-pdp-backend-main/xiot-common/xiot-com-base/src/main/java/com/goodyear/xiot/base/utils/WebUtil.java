package com.goodyear.xiot.base.utils;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.PrintWriter;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * @program xiot_platform
 * @description:
 * @author: fredric
 * @create: 2020/03/03 10:31
 */

public class WebUtil {

	public static void writeJSON(HttpServletResponse response, Object data) {
		try {
			response.setContentType("application/json");
			response.setCharacterEncoding("UTF-8");
			PrintWriter writer = response.getWriter();

			System.out.println(JsonUtil.toJSON(data));

			writer.write(JsonUtil.toJSON(data));
			writer.flush();
			writer.close();
		} catch (Exception e) {
			throw new RuntimeException(e);
		}
	}

	public static void writeHTML(HttpServletResponse response, Object data) {
		try {
			response.setContentType("text/html");
			response.setCharacterEncoding("UTF-8");
			PrintWriter writer = response.getWriter();
			writer.write(JsonUtil.toJSON(data));
			writer.flush();
			writer.close();
		} catch (Exception e) {
			throw new RuntimeException(e);
		}
	}

	public static Map<String, Object> getRequestParamMap(HttpServletRequest request) {

		Map<String, Object> paramMap = new LinkedHashMap<String, Object>();

		Enumeration<String> paramNames = request.getParameterNames();

		while (paramNames.hasMoreElements()) {
			String paramName = paramNames.nextElement();
			if (checkParamName(paramName)) {
				String[] paramValues = request.getParameterValues(paramName);
				if (paramValues.length != 0) {
					if (paramValues.length == 1) {
						paramMap.put(paramName, paramValues[0]);
					} else {
						StringBuilder paramValue = new StringBuilder("");
						for (int i = 0; i < paramValues.length; i++) {
							paramValue.append(paramValues[i]);
							if (i != paramValues.length - 1) {
								paramValue.append(StringUtil.SEPERATOR);
							}
						}
						paramMap.put(paramName, paramValue.toString());
					}
				}
			}
		}//while (paramNames.hasMoreElements()) {

		return paramMap;
	}

	private static boolean checkParamName(String paramName) {
		return !paramName.equals("_");
	}

	public static void sendError(int code, String message, HttpServletResponse response) {
		try {
			response.sendError(code, message);
		} catch (Exception e) {
			throw new RuntimeException(e);
		}
	}
}
