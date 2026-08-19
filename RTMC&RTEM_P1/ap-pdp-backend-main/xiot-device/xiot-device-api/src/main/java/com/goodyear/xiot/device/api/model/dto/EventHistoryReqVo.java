package com.goodyear.xiot.device.api.model.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2024/1/12 17:24
 **/
@Data
public class EventHistoryReqVo {
    @NotNull
    private List<String> devNos;
    @NotBlank
    private String prodNo;
    @NotBlank
    private String eventId;

    /**
     * 事件查询的条件
     */
    private Map<String, Object> queryDtos;

    private LocalDate start;
    private LocalDate end;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private LocalDateTime startTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private LocalDateTime endTime;

    private boolean oneYear=false;
}
