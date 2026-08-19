package com.goodyear.xiot.base.utils;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.google.gson.*;
import java.lang.reflect.Type;
import java.sql.Timestamp;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.goodyear.xiot.base.utils.StringUtil;


/**
 * @program xiot_platform
 * @description:
 * @author: fredric
 * @create: 2020/03/03 10:29
 */

public class JsonUtil {

	private static final Gson gson
			= new GsonBuilder()
			.registerTypeAdapter(Timestamp.class, new TimestampAdapter())
			.create();


	public static boolean isJson(String input){
		try{
			Object object = JSON.parseObject(input);
			return true;
		}catch(Exception e){
			return false;
		}
	}

	public static <T> String toJSON(T obj) {
		String jsonStr = "";
		try {
			jsonStr = JSON.toJSONString(obj, SerializerFeature.DisableCircularReferenceDetect);
		} catch (Exception e) {
			throw new RuntimeException(e);
		}
		return jsonStr;
	}

	public static <T> T fromJSON(String json, Class<T> type) {
		try {
			return (T) JSON.parseArray(json, type);
		} catch (Exception e) {
			throw new RuntimeException(e);
		}
	}

	public static <T> T fromJSONByGson(String json, Class<T> type) {
		try {
			T obj = gson.fromJson(json, type);
			return obj;
		} catch (Exception e) {
			throw new RuntimeException(e);
		}
	}



	public static class TimestampAdapter implements JsonSerializer<Timestamp>, JsonDeserializer<Timestamp> {

		@Override
		public Timestamp deserialize(JsonElement json, Type type, JsonDeserializationContext context) throws JsonParseException {
			if (json != null) {
				try {
					return new Timestamp(json.getAsLong());
				} catch (JsonParseException e) {
					throw e;
				}
			}
			return null;
		}

		@Override
		public JsonElement serialize(Timestamp value, Type type, JsonSerializationContext context) {
			if (value != null) {
				return new JsonPrimitive(value.getTime());
			}
			return null;
		}
	}


	/**
	 * Bean对象转JSON
	 *
	 * @param object
	 * @param dataFormatString
	 * @return
	 */
	public static String beanToJson(Object object, String dataFormatString) {
		if (object != null) {
			if (StringUtil.isEmpty(dataFormatString)) {
				return JSONObject.toJSONString(object);
			}
			return JSON.toJSONStringWithDateFormat(object, dataFormatString);
		} else {
			return null;
		}
	}

	/**
	 * Bean对象转JSON
	 *
	 * @param object
	 * @return
	 */
	public static String beanToJson(Object object) {
		if (object != null) {
			return JSON.toJSONString(object);
		} else {
			return null;
		}
	}

	/**
	 * String转JSON字符串
	 *
	 * @param key
	 * @param value
	 * @return
	 */
	public static String stringToJsonByFastjson(String key, String value) {
		if (StringUtil.isEmpty(key) || StringUtil.isEmpty(value)) {
			return null;
		}
		Map<String, String> map = new HashMap<String, String>(16);
		map.put(key, value);
		return beanToJson(map, null);
	}

	/**
	 * 将json字符串转换成对象
	 *
	 * @param json
	 * @param clazz
	 * @return
	 */
	public static Object jsonToBean(String json, Object clazz) {
		if (StringUtil.isEmpty(json) || clazz == null) {
			return null;
		}
		return JSON.parseObject(json, clazz.getClass());
	}

	/**
	 * json字符串转map
	 *
	 * @param json
	 * @return
	 */
	@SuppressWarnings("unchecked")
	public static Map<String, Object> jsonToMap(String json) {
		if (StringUtil.isEmpty(json)) {
			return null;
		}
		return JSON.parseObject(json, Map.class);
	}

	public static String hcyFormat(Object jsonObject){
		String str=JSON.toJSONString(jsonObject,SerializerFeature.WriteMapNullValue);
		return hcyFormatStr(str);
	}
	public static String hcyFormatStr(String str){
		return responseFormat(str);

	}
	/**
	 * @param resString
	 * @return String
	 * @throws
	 * @Description 响应数据格式化
	 * @author lgh
	 * @date 2018/10/29-13:45
	 */
	private  static String responseFormat(String resString){

		StringBuffer jsonForMatStr = new StringBuffer();
		int level = 0;
		for(int index=0;index<resString.length();index++)//将字符串中的字符逐个按行输出
		{
			//获取s中的每个字符
			char c = resString.charAt(index);

			//level大于0并且jsonForMatStr中的最后一个字符为\n,jsonForMatStr加入\t
			if (level > 0  && '\n' == jsonForMatStr.charAt(jsonForMatStr.length() - 1)) {
				jsonForMatStr.append(getLevelStr(level));
			}
			//遇到"{"和"["要增加空格和换行，遇到"}"和"]"要减少空格，以对应，遇到","要换行
			switch (c) {
				case '{':
				case '[':
					jsonForMatStr.append(c + "\n");
					level++;
					break;
				case ',':
					jsonForMatStr.append(c + "\n");
					break;
				case '}':
				case ']':
					jsonForMatStr.append("\n");
					level--;
					jsonForMatStr.append(getLevelStr(level));
					jsonForMatStr.append(c);
					break;
				default:
					jsonForMatStr.append(c);
					break;
			}
		}
		return jsonForMatStr.toString();
	}
	/**
	 * @param level
	 * @return
	 * @throws
	 * @author lgh
	 * @date 2018/10/29-14:29
	 */
	private static String getLevelStr(int level) {
		StringBuffer levelStr = new StringBuffer();
		for (int levelI = 0; levelI < level; levelI++) {
			levelStr.append("\t");
		}
		return levelStr.toString();
	}
}
