package com.goodyear.xiot.system.api.model.vo;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * <p>
 * 菜单管理
 * </p>
 *
 * @author SPF
 * @since 2021-12-02
 */
@Data
public class XiotSystemMenuVo {

    private static final long serialVersionUID = 1L;

    @TableId(value = "menu_id", type = IdType.AUTO)
    private Long menuId;

    /**
     * 父菜单ID，一级菜单为0
     */
    private Long parentId;

    /**
     * 菜单名称
     */
    private String name;

    /**
     * 菜单URL
     */
    private String url;

    /**
     * 授权(多个用逗号分隔，如：user:list,user:create)
     */
    private String perms;

    /**
     * 类型   0：目录   1：菜单   2：按钮
     */
    private Long type;

    /**
     * 菜单图标
     */
    private String icon;

    /**
     * 排序
     */
    private Long orderNum;

    /**
     * 扩展字段
     */
    private String ext;

    /**
     * 向上移动次数,前端用
     */
    private Integer moveCount;

    /**
     * 是否必选项 0:否 1:是
     */
    private Boolean isRequired;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

}
