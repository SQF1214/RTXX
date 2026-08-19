package com.goodyear.xiot.device.srv.base.constant;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2022/4/14 11:08
 **/
public enum ESStoreStrategyEnum {
    /**
     * es pipeline 名称和时间格式
     */
    DAY("dailyIndex", "yyyyMMdd"),
    MONTH("monthlyIndex", "yyyyMM"),
    YEAR("yearlyIndex", "yyyy"),
    NONE(null, null);
    private final String pipelineName;
    private final String format;


    ESStoreStrategyEnum(String pipelineName, String format) {
        this.pipelineName = pipelineName;
        this.format = format;
    }

    public String getPipelineName() {
        return pipelineName;
    }

    public String getFormat() {
        return format;
    }

}
