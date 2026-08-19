package com.goodyear.xiot.device.srv.base.dto;

import com.goodyear.xiot.device.srv.entity.PsMonitorPos;
import com.goodyear.xiot.device.srv.entity.PsMonitorPos;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2023/11/30 17:16
 **/
@Data
@EqualsAndHashCode(callSuper = true)
public class PosExportDto extends PsMonitorPos {
    private Integer id;
    private String systemtype;
    private String wsLvel1;
    private String wsLvel2;
    private String wsLvel3;
    private Long deviceSum;
    private String prodNames;
    private String username;

}
