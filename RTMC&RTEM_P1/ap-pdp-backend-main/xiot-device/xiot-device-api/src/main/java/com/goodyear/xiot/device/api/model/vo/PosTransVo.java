package com.goodyear.xiot.device.api.model.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2024/1/3 16:23
 **/
@Data
public class PosTransVo {
    private Long id;
    private String devNo;
    private String devName;
    private String prodName;
    private String sourcePosId;
    private String targetPosId;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;
    private String description;
    private String username;
    private Long createBy;
}
