package com.goodyear.xiot.alarm.api.model.vo;

import java.io.Serializable;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * @author : TT
 * @date : 2025-07-23
 * @description :
 **/
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
public class AlarmFailureModeVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private String failureModeName;
    private String sensorType;
}
