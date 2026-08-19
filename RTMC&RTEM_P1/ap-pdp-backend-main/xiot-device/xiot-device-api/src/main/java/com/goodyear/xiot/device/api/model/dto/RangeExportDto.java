package com.goodyear.xiot.device.api.model.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2023/12/1 9:18
 **/
@Data
public class RangeExportDto {
    private Integer id;
    private String wsLvel1;
    private String wsLvel2;
    private String wsLvel3;
    private Long devNum;
    private Long posNum;
    private LocalDateTime createTime;
    private Long createBy;
    private String username;
}
