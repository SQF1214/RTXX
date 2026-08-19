package com.goodyear.xiot.system.srv.web.frontend.unified.dto;

import lombok.Data;

/**
 * @author dushixiang
 * @date 2021/3/27 12:03 下午
 */
@Data
public class Topic {
    private String name;
    private Integer partitionsCount;
    private Integer consumerGroupCount;
    private Integer replicaCount;
    private Long totalLogSize;
}
