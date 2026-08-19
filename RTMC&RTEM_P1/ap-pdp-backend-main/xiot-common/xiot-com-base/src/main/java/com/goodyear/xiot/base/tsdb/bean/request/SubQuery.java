package com.goodyear.xiot.base.tsdb.bean.request;

import com.goodyear.xiot.base.utils.StringUtil;
import com.goodyear.xiot.base.tsdb.constant.Aggregator;
import com.goodyear.xiot.base.utils.StringUtil;
import lombok.Data;
import lombok.ToString;

import java.util.HashMap;
import java.util.Map;

/**
 * @program xiot_platform
 * @description:
 * @author: fredric
 * @create: 2020/03/10 07:45
 */
@Data
@ToString
public class SubQuery {

	private String aggregator;

	private String metric;

	private Map<String, String> tags;



	public static MetricBuilder metric(String metric){
		return new MetricBuilder(metric);
	}

	public static AggregatorBuilder aggregate(String aggregator){
		return new AggregatorBuilder(aggregator);
	}


	public static class MetricBuilder {
		private String metric;

		public MetricBuilder(String metric) {
			this.metric = metric;
		}

		public Builder aggregator(String aggregator) {
			return new Builder(metric, aggregator);
		}
	}

	public static class AggregatorBuilder {
		private String aggregator;

		public AggregatorBuilder(String aggregator) {
			this.aggregator = aggregator;
		}

		public Builder metric(String metric) {
			return new Builder(metric, aggregator);
		}
	}



	//SubQuery 的 构造器
	public static class Builder{

		private String aggregator;

		private String metric;

		private Map<String, String> tags = new HashMap<>();

		public Builder(String metric, String aggregator){

			if(StringUtil.isEmpty(metric)){
				throw new IllegalArgumentException("metric input empty");
			}

			this.aggregator = aggregator;
			this.metric     = metric;
		}

		public Builder tags(Map<String, String> tags){
			this.tags.putAll(tags);
			return this;
		}


		public SubQuery build(){
			SubQuery subQuery = new SubQuery();

			subQuery.aggregator = this.aggregator;
			subQuery.metric     = this.metric;
			subQuery.tags       = this.tags;

			return subQuery;
		}
	}
}
