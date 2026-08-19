package com.goodyear.xiot.device.srv.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Date;

@EqualsAndHashCode(callSuper = true)
@Data
@TableName("fault_snapshot_detail")
public class FaultSnapshotDetail extends Model<FaultSnapshotDetail> {
    private static final long serialVersionUID = 1L;
    @TableId(type = IdType.AUTO)
    private Long id;
    //快照ID
    private Long snapshotId;
    //设备部件名称
    private String equipmentPartName;
    //设备名称
    private String equipmentName;
    //部件名称
    private String subPartName;
    //区域
    private String area;
    //传感器ID
    private String sensorId;
    //数据点ID
    private String dataPointId;
    //告警配置ID
    private Long alarmConId;
    private String syncType;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;
    @Override
    protected Serializable pkVal() {
        return this.id;
    }
}
