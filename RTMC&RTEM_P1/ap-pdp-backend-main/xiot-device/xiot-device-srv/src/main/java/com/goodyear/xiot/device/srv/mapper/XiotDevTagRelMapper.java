package com.goodyear.xiot.device.srv.mapper;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.device.api.model.vo.XiotDevTagRelVo;
import com.goodyear.xiot.device.srv.entity.XiotDevTagRel;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * <p>
 * 标签关系表表 Mapper 接口
 * </p>
 *
 * @author SPF
 * @since 2021-11-16
 */
public interface XiotDevTagRelMapper extends BaseMapper<XiotDevTagRel> {

    @Select("SELECT device.dev_name, prod.prod_name, ps_monitor_range.monitor_range_name,tagrel.id tag_rel_id, extra_fields ->> '$.deviceCompany' as device_company, device.status FROM xiot_dev_device device JOIN xiot_dev_prod prod ON device.prod_id = prod.prod_id JOIN xiot_dev_tag_rel tagrel ON device.id = tagrel.dev_id LEFT JOIN ps_monitor_pos pos ON device.pos_id = pos.pos_id left JOIN ps_monitor_range ON ps_monitor_range.monitor_range_id = pos.monitor_range_id  ${ew.customSqlSegment} ")
    Page<XiotDevTagRelVo> getDeviceByTagId(Page<XiotDevTagRelVo> page,@Param(Constants.WRAPPER) Wrapper<XiotDevTagRel> qw);


    @Select("\tSELECT count(*) FROM xiot_dev_tag_rel WHERE tag_id = #{tagId} AND dev_id = #{devId}")
    int getTagDevValue(@Param("tagId") Long tagId, @Param("devId") Long devId);

    @Select("\tSELECT count(*) FROM xiot_dev_tag_rel WHERE tag_id = #{tagId} AND prod_id = #{prodId}")
    int getTagProdValue(@Param("tagId") Long tagId, @Param("prodId") Long prodId);

    @Select("SELECT\n" +
            "\trel.id,\n" +
            "\trel.tag_id,\n" +
            "\ttag.tenant_id,\n" +
            "\ttag.tag_key,\n" +
            "\ttag.tag_value,\n" +
            "\trel.dev_id \n" +
            "FROM\n" +
            "\txiot_dev_tag_rel rel\n" +
            "\tJOIN xiot_dev_tag tag ON rel.tag_id = tag.id \n" +
            "WHERE\n" +
            "\tdev_id IS NOT NULL")
    List<XiotDevTagRelVo> selectDevList();

    @Select("SELECT\n" +
            "\trel.id,\n" +
            "\trel.tag_id,\n" +
            "\ttag.tenant_id,\n" +
            "\ttag.tag_key,\n" +
            "\ttag.tag_value,\n" +
            "\trel.prod_id \n" +
            "FROM\n" +
            "\txiot_dev_tag_rel rel\n" +
            "\tJOIN xiot_dev_tag tag ON rel.tag_id = tag.id \n" +
            "WHERE\n" +
            "\tprod_id IS NOT NULL")
    List<XiotDevTagRelVo> selectProdList();

    //设备总数
    @Select("select count(*) from xiot_dev_tag_rel dev_id where dev_id is not null AND tag_id = #{id};")
    int getCount(@Param("id") String tagId);

    @Select("select count(*) from xiot_dev_tag_rel rel,xiot_dev_device dev WHERE dev.id = rel.dev_id  AND dev.`status` = 1 and rel.tag_id = #{tagId}")
    int getStatus(@Param("tagId") String tagId);

    @Select("select count(*) from xiot_dev_tag_rel rel,xiot_dev_device dev WHERE dev.id = rel.dev_id  AND dev.`is_enabled` = 1  and rel.tag_id = #{tagId} ")
    int getIsEnabled(@Param("tagId") String tagId);

    Page<XiotDevTagRelVo> getPage(Page<XiotDevTagRelVo> page, List<XiotDevTagRelVo> filterTagList);

    @Select("SELECT\n" +
            "\trel.*,\n" +
            "\tprod.*,\n" +
            "\ttype.* \n" +
            "FROM\n" +
            "\txiot_dev_tag_rel rel\n" +
            "\tLEFT JOIN ( xiot_dev_prod prod LEFT JOIN xiot_dev_prod_type type ON prod.prod_type_id = type.prod_type_id ) ON prod.prod_id = rel.prod_id \n" +
            "WHERE\n" +
            "\trel.prod_id = #{prodId} \n" +
            "\tAND rel.tag_id = #{tagId} ")
    XiotDevTagRelVo getProdById(@Param("prodId") Long prodId, @Param("tagId") Long tagId);

    //设备总数
    @Select("\tselect count(*) from xiot_dev_tag_rel dev_id where prod_id is not null AND tag_id = #{id};")
    int getProdCount(@Param("id") String tagId);

    @Select("SELECT p.*, t.*, d.*, rel.* FROM xiot_dev_tag_rel rel JOIN xiot_dev_device d ON d.id = rel.dev_id JOIN ( xiot_dev_prod p LEFT JOIN xiot_dev_prod_type t ON t.prod_type_id = p.prod_type_id ) ON p.prod_id = d.prod_id " +
            "WHERE rel.dev_id = #{devId} AND rel.tag_id = #{tagId} and d.is_delete = 0")
    XiotDevTagRelVo getDevById(@Param("devId") Long devId, @Param("tagId") Long tagId);

    @Select("SELECT\n" +
            "\t*\n" +
            "FROM\n" +
            "\txiot_dev_tag_rel rel\n" +
            "\tLEFT JOIN xiot_dev_device d ON d.id = rel.dev_id\n" +
            "\tLEFT JOIN ( xiot_dev_prod p LEFT JOIN xiot_dev_prod_type t ON t.prod_type_id = p.prod_type_id ) ON p.prod_id = d.prod_id WHERE rel.tag_id = #{tag}")
    List<XiotDevTagRelVo> getProdNameList(@Param("tag") String tagId);

    @Select ( "DELETE FROM xiot_dev_tag_rel r WHERE r.tag_id = #{tagId}" )
    void deleteByTagId (@Param("tagId")Long id);

    @Select("select rel_id from xiot_dev_tag_rel tagrel join xiot_dev_tag tag on tag.id = tagrel.tag_id ${ew.customSqlSegment}")
    List<String> getRelIds(@Param(Constants.WRAPPER) Wrapper<XiotDevTagRel> qw);

    @Select("<script>select tagrel.id,tagrel.tag_id,tagrel.rel_id from xiot_dev_tag_rel tagrel join xiot_dev_tag tag on tag.id = tagrel.tag_id where tag_type =#{tagType} <if test=\"relId !=null and relId != '' \"> and  tagrel.rel_id=#{relId} </if></script>")
    List<XiotDevTagRelVo> findByTagType(String tagType,String relId);
}
