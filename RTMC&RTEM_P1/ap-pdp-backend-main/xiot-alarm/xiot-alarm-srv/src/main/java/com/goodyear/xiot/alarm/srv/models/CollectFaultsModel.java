package com.goodyear.xiot.alarm.srv.models;

import lombok.Data;
import lombok.ToString;

import java.util.Date;

/**
 * @Author 肖扬
 * @Date 2022-01-15 16:32
 **/
@Data
@ToString
public class CollectFaultsModel {
    private Date lastTime;
    private String value;
}
