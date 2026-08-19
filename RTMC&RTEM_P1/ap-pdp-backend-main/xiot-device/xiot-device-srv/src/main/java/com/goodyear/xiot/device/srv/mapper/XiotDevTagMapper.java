package com.goodyear.xiot.device.srv.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.goodyear.xiot.device.srv.entity.XiotDevTag;
import com.goodyear.xiot.device.srv.entity.XiotDevTag;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * <p>
 * 设备表 Mapper 接口
 * </p>
 *
 * @author SPF
 * @since 2021-11-16
 */
public interface XiotDevTagMapper extends BaseMapper<XiotDevTag> {


    List<XiotDevTag> getDeviceTagList(@Param("list") List<Long> permIdList);


    List<XiotDevTag> getProdTagList(@Param("list") List<Long> permIdList);


    @Select("SELECT id,tag_value,tenant_id from xiot_dev_tag WHERE tag_key = #{key} AND tag_type = #{tagType}")
    List<XiotDevTag> getTagListByKey(@Param("key") String key,@Param("tagType") String tagType);

    @Select("\tSELECT count(*) FROM xiot_dev_tag WHERE tag_key = #{tagKey} AND tag_value = #{tagValue} AND tag_type = #{tagType}")
    int getTageValue(@Param("tagKey") String tagKey, @Param("tagValue") String tagValue, @Param("tagType") String tagType);
}
