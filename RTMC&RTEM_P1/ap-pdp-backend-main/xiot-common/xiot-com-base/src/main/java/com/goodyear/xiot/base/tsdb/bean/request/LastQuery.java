package com.goodyear.xiot.base.tsdb.bean.request;

import com.goodyear.xiot.base.utils.StringUtil;
import lombok.Data;
import lombok.ToString;

import java.util.List;

/**
 * @version: V1.0
 * @author: Fredric
 * @className: LastQuery
 * @packageName: com.goodyear.xiot.base.tsdb.bean.request
 * @description: query last接口的请求bean
 * @data: 2020/3/29 10:25 上午
 **/
@Data
@ToString
public class LastQuery {

    private List<SubQuery> queries;
    private Long backScan;
    private Boolean resolveNames;

    public static Builder queries(List<SubQuery> queries){
        return new Builder(queries);
    }

    public static class Builder{
        private List<SubQuery> queries;
        private Long backScan;
        private Boolean resolveNames;

        public Builder(List<SubQuery> queries){
            this.queries = queries;
        }

        public LastQuery.Builder backScan(Long backScan){
            this.backScan = backScan;
            return this;
        }

        public LastQuery build(){
            LastQuery lastQuery = new LastQuery();
            lastQuery.backScan  = this.backScan;
            lastQuery.queries   = this.queries;
            lastQuery.resolveNames =this.resolveNames;
            return lastQuery;
        }
    }
}
