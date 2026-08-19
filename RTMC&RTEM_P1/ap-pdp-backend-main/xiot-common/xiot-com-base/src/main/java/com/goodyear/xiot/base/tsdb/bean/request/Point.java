package com.goodyear.xiot.base.tsdb.bean.request;

import com.goodyear.xiot.base.utils.StringUtil;
import com.goodyear.xiot.base.utils.StringUtil;
import lombok.Data;
import lombok.ToString;
import org.apache.commons.collections.MapUtils;

import java.util.HashMap;
import java.util.Map;

/**
 * @program xiot_platform
 * @description: 采用构造器的方式构建消息
 * @author: fredric
 * @create: 2020/03/09 15:02
 */
@Data
@ToString
public class Point {

	private String metric;
	private Map<String, String> tags = new HashMap<>();
	private String value;
	private long timestamp;

	public static Builder metric(String metric){
		return new Builder(metric);
	}

	public static class Builder{

		private String metric;
		private Map<String, String> tags = new HashMap<>();
		private String value;
		private long timestamp;

		public Builder(String metric){
			if(StringUtil.isEmpty(metric)){
				throw new IllegalArgumentException("metric input empty");
			}

			this.metric = metric;
		}

		public Builder value(final long timestamp, final String value){

			if(StringUtil.isEmpty(value)){
				throw new IllegalArgumentException("value input empty");
			}

			if(0 == timestamp){
				throw new IllegalArgumentException("timestamp input empty");
			}

			this.timestamp = timestamp;
			this.value     = value;

			return this;
		}


		public Builder tag(final String name, final String value){

			if(StringUtil.isEmpty(name)){
				throw new IllegalArgumentException("tag name input empty");
			}

			if(StringUtil.isEmpty(value)){
				throw new IllegalArgumentException("tag value input empty");
			}

			tags.put(name, value);

			return this;
		}

		public Builder tag(final Map<String, String> tags){

			if(MapUtils.isNotEmpty(tags)){
				tags.putAll(tags);
			}

			return this;
		}

		public Point build(){

			Point point     = new Point();
			point.metric    = this.metric;
			point.timestamp = this.timestamp;
			point.value     = this.value;
			point.tags      = this.tags;

			return point;
		}

	}



}
