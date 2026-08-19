package com.goodyear.xiot.device.srv.entity;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 采集点配置信息表
 * </p>
 *
 * @author wjm
 * @since 2025-07-08
 */
@Getter
@Setter
@TableName("favorite_user")
public class FavoriteUser extends Model<FavoriteUser> {

    private static final long serialVersionUID = 1L;

    /**
     * 自增主键ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    @ExcelIgnore
    private Integer id;

   private String favoriteNo;
   private String sort;

   private Integer userId;
   // 0 是 1 不是
   private String isFavorite;

    @Override
    protected Serializable pkVal() {
        return this.id;
    }

}
