package com.goodyear.xiot.base.message;

import lombok.Data;
import lombok.ToString;

/**
 * @program xiot_platform
 * @description:
 * @author: fredric
 * @create: 2020/03/09 18:03
 */
@Data
@ToString
public class EventDto {

	private Long eventId;

	private String strategyId;
	private String strategyVersion;

	private MetricDto metricDto;

}
