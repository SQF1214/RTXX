package com.goodyear.xiot.device.api.model.vo;

import java.io.Serializable;
import lombok.Data;

/**
 * @author : TT
 * @date : 2025-07-18
 * @description :
 **/
@Data
public class AlarmConditionVo implements Serializable {

    private static final long serialVersionUID = 1L;

    private String sign;
    private String area;
    private String equipmentName;
    private String equipmentPartName;
    private String subPartName;
}
