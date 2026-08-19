package com.goodyear.xiot.device.api.model.vo;

import com.goodyear.xiot.device.api.model.dto.XiotDevDeviceDto;
import com.goodyear.xiot.device.api.model.dto.XiotDevRegionDto;
import com.goodyear.xiot.device.api.model.dto.XiotDevDeviceDto;
import com.goodyear.xiot.device.api.model.dto.XiotDevRegionDto;
import lombok.Data;

/**
 * 〈功能概述〉<br>
 *
 * @className: XiotDevRegionDeviceVo
 * @package: com.goodyear.xiot.device.api.model.vo
 * @author: fred
 * @date: 2021/11/16 16:13
 */
@Data
public class XiotDevRegionDeviceVo {
    private Long id;
    private Long regionId;
    private Long deviceId;
    private XiotDevRegionDto regionInfo;
    private XiotDevDeviceDto deviceInfo;
}
