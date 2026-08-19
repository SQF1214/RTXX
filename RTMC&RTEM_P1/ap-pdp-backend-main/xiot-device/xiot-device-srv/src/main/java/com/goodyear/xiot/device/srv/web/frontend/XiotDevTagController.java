package com.goodyear.xiot.device.srv.web.frontend;


import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.device.api.model.vo.*;
import com.goodyear.xiot.device.srv.base.constant.XiotDevConstant;
import com.goodyear.xiot.device.srv.base.dto.UserDomain;
import com.goodyear.xiot.device.srv.config.inspector.BizContext;
import com.goodyear.xiot.device.srv.entity.XiotDevDevice;
import com.goodyear.xiot.device.srv.entity.XiotDevProd;
import com.goodyear.xiot.device.srv.entity.XiotDevTag;
import com.goodyear.xiot.device.srv.mapper.XiotDevTagMapper;
import com.goodyear.xiot.device.srv.service.*;
import com.goodyear.xiot.system.api.operatorLog.OperatorLog;
import com.goodyear.xiot.system.api.operatorLog.OperatorType;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.utils.BeanCopyUtil;
import com.goodyear.xiot.device.api.model.constant.DeviceConstant;
import com.goodyear.xiot.device.api.validate.InsertValidate;
import com.goodyear.xiot.device.api.validate.UpdateValidate;
import com.goodyear.xiot.device.srv.base.controller.DevBaseController;
import com.goodyear.xiot.device.srv.util.PageUtils;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.BeanUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * @author SPF
 * @since 2021-11-16
 */
@RestController
@RequestMapping("/dev/tag")
@Api(tags = "标签控制器")
public class XiotDevTagController extends DevBaseController {
    @Resource
    private XiotDevTagService xiotDevTagService;
    @Resource
    private XiotDevPermsService xiotDevPermsService;
    @Resource
    private XiotDevTagRelService tagRelService;
    @Resource
    private XiotDevDeviceService deviceService;
    @Resource
    private XiotDevProdService prodService;
    @Resource
    private XiotDevTagMapper xiotDevTagMapper;
    @Resource
    private PsMonitorPosService posService;

    @RequestMapping(value = "/filter", method = RequestMethod.POST)
    @ApiOperation("过滤查询")
    public R<List<XiotDevTag>> filter(@RequestParam String type) {
        UserDomain domain = getUserDomain();
        List<XiotDevTag> tags = xiotDevTagService.getFilterTagList(domain, type);
        return new R<>(tags);
    }

    @RequestMapping(value = "/getDevListNotHaveTags", method = RequestMethod.POST)
    @ApiOperation("过滤没有指定标签的设备和产品")
    public R<Page> getDevListNotHaveTags(@RequestBody @Validated TagDeviceListVo deviceListVo, @RequestParam Long current, @RequestParam Long size) {
        String type = deviceListVo.getType();
        UserDomain domain = getUserDomain();
        if ("pos".equals(type)) {
            PsMonitorPageReqVo posReqVo = new PsMonitorPageReqVo();
            BeanUtils.copyProperties(deviceListVo, posReqVo);
            posReqVo.setNotInTagId(deviceListVo.getTagId());
            Page<PsMonitorPosVo> page = posService.page(new Page<>(current, size), posReqVo);
            return new R<>(page);
        }
        List<Long> permIdList = xiotDevPermsService.getPermList(type, domain);
        if (permIdList.isEmpty()) {
            return new R<>(R.SUCCESS,"未找到数据",null);
        }
        Set<Long> devOrProdIdSet = tagRelService.getDevOrProdIdQuery(Collections.singletonList(deviceListVo.getTagId()), type);
        if (XiotDevConstant.DEV_PERM_TYPE_DEVICE.equals(type)) {
            Page<XiotDevDeviceVo> page = deviceService.getPage(new Page<>(current, size), Wrappers.<XiotDevDevice>query()
                    .eq(deviceListVo.getProdTypeId() != null, "prod_type_id", deviceListVo.getProdTypeId())
                    .eq(deviceListVo.getProdId() != null, "prod_id", deviceListVo.getProdId())
                    .like(CharSequenceUtil.isNotBlank(deviceListVo.getProdName()), "prod_name", deviceListVo.getProdName())
                    .like(CharSequenceUtil.isNotBlank(deviceListVo.getDevName()), "dev_name", deviceListVo.getDevName())
                    .in("id", permIdList)
                    .notIn(CollectionUtils.isNotEmpty(devOrProdIdSet), "id", devOrProdIdSet)
                    .eq("is_delete", DeviceConstant.NOT_DELETE));
            return new R<>(page);
        } else if (XiotDevConstant.DEV_PERM_TYPE_PRODUCT.equals(type)) {
            Page<XiotDevProdVo> page = prodService.getPage(new Page<>(current, size), Wrappers.<XiotDevProd>lambdaQuery()
                    .like(CharSequenceUtil.isNotBlank(deviceListVo.getProdName()), XiotDevProd::getProdName, deviceListVo.getProdName())
                    .eq(deviceListVo.getProdTypeId() != null, XiotDevProd::getProdTypeId, deviceListVo.getProdTypeId())
                    .in(XiotDevProd::getProdId, permIdList)
                    .notIn(CollectionUtils.isNotEmpty(devOrProdIdSet), XiotDevProd::getProdId, devOrProdIdSet)
                    .eq(XiotDevProd::getIsDelete, DeviceConstant.NOT_DELETE));
            Page<XiotDevProdVo> voPage = PageUtils.init(page, XiotDevProdVo::new);
            return new R<>(voPage);
        }
        return new R<>(R.FAIL, "类型输入错误，请检查", null);
    }

    @RequestMapping(value = "/getbykey", method = RequestMethod.POST)
    @ApiOperation("根据标签查询")
    public R<List<XiotDevTag>> byKey(@RequestParam String key, @RequestParam String type) {
        List<XiotDevTag> filterTagList = xiotDevTagService.getTagValueList(key, type);

        if (CollectionUtils.isEmpty(filterTagList)) {
            return new R<>(filterTagList, "未查找到数据");
        }
        return new R<>(filterTagList);
    }


    @RequestMapping(value = "/getkey", method = RequestMethod.POST)
    @ApiOperation("获取标签")
    public R<List<String>> getkey(@RequestParam String type) {
        List<String> data = new ArrayList<>();
        QueryWrapper<XiotDevTag> qw = new QueryWrapper<>();
        qw.select("distinct tag_key").eq("tag_type", type);
        List<XiotDevTag> devTags = xiotDevTagMapper.selectList(qw);
        for (XiotDevTag devTag : devTags) {
            data.add(devTag.getTagKey());
        }
        if (CollectionUtils.isEmpty(data)) {
            return new R<>(data, "未查找到数据");
        }
        return new R<>(data);
    }

    @ApiOperation("新增标签")
    @RequestMapping(value = "/addTag", method = RequestMethod.POST)
    @OperatorLog(operation = "新增标签", operatorType = OperatorType.SYSTEM)
    public R<XiotDevTagVo> addTag(@RequestBody @Validated({InsertValidate.class}) XiotDevTagVo xiotDevTagVo) {
        XiotDevTag xiotDevTag = new XiotDevTag();
        xiotDevTag.setTenantId(BizContext.getTenantId());
        int tageValue = xiotDevTagMapper.getTageValue(xiotDevTagVo.getTagKey(), xiotDevTagVo.getTagValue(), xiotDevTagVo.getTagType());
        BeanCopyUtil.copyProperties(xiotDevTagVo, xiotDevTag);

        if (tageValue == 0 && xiotDevTagVo.getId() == null) {
            xiotDevTagService.save(xiotDevTag);
        } else {
            return new R<>(R.FAIL, "标签值重复:", xiotDevTagVo);
        }
        return new R<>(R.SUCCESS, "【新增】成功:", xiotDevTagVo);
    }


    @ApiOperation("修改标签")
    @OperatorLog(operation = "修改标签", operatorType = OperatorType.SYSTEM)
    @RequestMapping(value = "/updateTag", method = RequestMethod.POST)
    public R<XiotDevTagVo> updateTag(@RequestBody @Validated({UpdateValidate.class}) XiotDevTagVo xiotDevTagVo) {
        XiotDevTag xiotDevTag = new XiotDevTag();
        BeanCopyUtil.copyProperties(xiotDevTagVo, xiotDevTag);
        xiotDevTag.setTenantId(BizContext.getTenantId());
        xiotDevTagService.updateById(xiotDevTag);
        return new R<>(R.SUCCESS, "【修改】成功:", xiotDevTagVo);
    }

    @ApiOperation("删除标签")
    @OperatorLog(operation = "删除标签", operatorType = OperatorType.SYSTEM)
    @RequestMapping(value = "/delete", method = RequestMethod.POST)
    public R<List<Long>> deleteTag(@RequestParam List<Long> ids) {
        for (Long id : ids) {
//            List<XiotDevTagRelVo> devList = xiotDevTagRelService.getDevList(id.toString());
//            List<XiotDevTagRelVo> prodList = xiotDevTagRelService.getProdList(id.toString());
//            if (!devList.isEmpty() || !prodList.isEmpty()) {
//                return new R<>(R.FAIL, "请先删除标签下产品或设备：", ids);
//            }
            xiotDevTagService.deleteById(id);
        }

        //    xiotDevTagService.removeByIds(ids);

        return new R<>(R.SUCCESS, "【删除】成功：", ids);
    }

    @RequestMapping(value = "/getlist", method = RequestMethod.POST)
    @ApiOperation("根据标签类型查询")
    public R<List<XiotDevTag>> getlist(@RequestParam String type) {
        List<XiotDevTag> tags = xiotDevTagService.getByTypeList(type);
        if (CollectionUtils.isEmpty(tags)) {
            return new R<>(tags, "未查找到数据");
        }
        return new R<>(tags);

    }
}
