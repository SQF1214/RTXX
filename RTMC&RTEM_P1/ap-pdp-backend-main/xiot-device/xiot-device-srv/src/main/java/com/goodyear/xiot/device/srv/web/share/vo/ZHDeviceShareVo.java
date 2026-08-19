package com.goodyear.xiot.device.srv.web.share.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.goodyear.xiot.device.api.model.dto.DeviceExportDto;
import com.goodyear.xiot.device.api.model.vo.DevicePropVo;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2023/10/19 15:19
 **/
@Data
@EqualsAndHashCode(callSuper = false)
public class ZHDeviceShareVo extends DeviceExportDto {
    private List<Map<String, Object>> jcyz;
    private String level1RangeId;
    private List<DevicePropVo> realData;
    /**
     * 告警原因
     */
    private String alarmInfo;
    /**
     * 告警时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime alarmTime;
    /**
     * 设备照片
     */
    private List<String> pictures;


}
