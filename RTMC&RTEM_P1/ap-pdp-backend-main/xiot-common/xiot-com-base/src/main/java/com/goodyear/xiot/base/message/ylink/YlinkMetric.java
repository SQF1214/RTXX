package com.goodyear.xiot.base.message.ylink;

import lombok.Data;
import lombok.ToString;

import java.util.HashMap;
import java.util.Map;

/**
 * User: fredric
 * Date: 2020/3/14
 * Time: 9:53 上午
 * Description:
 */
@Data
@ToString
public class YlinkMetric {

    private String metric;
    private String value;
    private Long timestamp;

//     方便模拟器获取每条反控消息对应的设备编码和物模型，以拼装对应的topic
//    private String productNo;
//    private String deviceNo;
    private String prodNo;
    private String devNo;

//    public String getProductNo(){
//        return  prodNo;
//    }
//
//    public String getDeviceNo(){
//        return  devNo;
//    }
//
//    public void setProductNo(String productNo){
//        prodNo=productNo;
//    }
//
//    public void setDeviceNo(String deviceNo){  devNo=deviceNo;
//    }


}


