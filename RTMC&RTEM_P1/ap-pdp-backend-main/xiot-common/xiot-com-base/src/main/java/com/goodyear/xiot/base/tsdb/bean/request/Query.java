package com.goodyear.xiot.base.tsdb.bean.request;

import com.goodyear.xiot.base.utils.StringUtil;
import com.goodyear.xiot.base.utils.StringUtil;
import lombok.Data;
import lombok.ToString;
import org.apache.commons.collections.CollectionUtils;

import java.util.List;

/**
 * @program xiot_platform
 * @description:
 *
 *  http://opentsdb.net/docs/build/html/api_http/query/index.html
 *
 *  @author: fredric
 * @create: 2020/03/09 18:01
 */
@Data
@ToString
public class Query {

	//必选，开始时间, 可以是绝对时间戳，也可以是相对值，例如 1h-ago
	private String start;

	//可选，结束时间, 默认是当前，可以是绝对时间戳，也可以是相对值，例如 1s-ago
	private String end;

	//必选，至少一个子查询
	private List<SubQuery> queries;

	public static StartBuilder start(String start){
		return new StartBuilder(start);
	}

	public static QueriesBuilder queries(List<SubQuery> queries){
		return new QueriesBuilder(queries);
	}

	public static class StartBuilder{

		private String start;

		public StartBuilder(String start){
			this.start = start;
		}

		public Builder queries(List<SubQuery> queries){
			return new Builder(this.start, queries);
		}
	}

	public static class QueriesBuilder{

		private List<SubQuery> queries;

		public QueriesBuilder(List<SubQuery> queries){
			this.queries = queries;
		}

		public Builder start(String start){
			return new Builder(start, this.queries);
		}
	}




	public static class Builder{

		private String start;
		private String end;
		private List<SubQuery> queries;

		public Builder(String start, List<SubQuery> queries){
			if(StringUtil.isEmpty(start)){
				throw new IllegalArgumentException("start input empty");
			}

			if(CollectionUtils.isEmpty(queries)){
				throw new IllegalArgumentException("queries input empty");
			}

			this.start   = start;
			this.queries = queries;
		}


		public Builder end(String end){
			if(StringUtil.isEmpty(end)){
				throw new IllegalArgumentException("end input empty");
			}

			this.end = end;
			return this;
		}

		public Query build(){

			Query query   = new Query();
			query.start   = this.start;
			query.end     = this.end;
			query.queries = this.queries;

			return query;
		}
	}
}
