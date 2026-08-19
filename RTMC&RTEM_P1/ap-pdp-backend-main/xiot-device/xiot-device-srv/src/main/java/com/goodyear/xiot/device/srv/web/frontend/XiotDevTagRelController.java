package com.goodyear.xiot.device.srv.web.frontend;


import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.device.srv.base.constant.XiotDevConstant;
import com.goodyear.xiot.device.srv.base.controller.DevBaseController;
import com.goodyear.xiot.device.srv.entity.PsMonitorPos;
import com.goodyear.xiot.device.srv.entity.XiotDevTagRel;
import com.goodyear.xiot.device.srv.mapper.PsMonitorPosMapper;
import com.goodyear.xiot.device.srv.mapper.XiotDevTagRelMapper;
import com.goodyear.xiot.device.srv.service.PsMonitorPosService;
import com.goodyear.xiot.device.srv.service.XiotDevTagRelService;
import com.goodyear.xiot.system.api.operatorLog.OperatorLog;
import com.goodyear.xiot.system.api.operatorLog.OperatorType;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.device.api.model.constant.DeviceConstant;
import com.goodyear.xiot.device.api.model.vo.PsMonitorPosVo;
import com.goodyear.xiot.device.api.model.vo.TagRelReqVo;
import com.goodyear.xiot.device.api.model.vo.XiotDevTagRelVo;
import com.goodyear.xiot.device.api.model.vo.XiotDevTagStatusVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.Assert;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @author SPF
 * @since 2021-11-16
 */
@Slf4j
@RestController
@RequestMapping("/dev/tag/rel")
@Api(tags = "标签关系控制器")
public class XiotDevTagRelController extends DevBaseController {
    @Resource
    private XiotDevTagRelService tagRelService;
    @Resource
    private XiotDevTagRelMapper tagRelMapper;
    @Resource
    private PsMonitorPosService posService;
    @Resource
    private PsMonitorPosMapper posMapper;

    /**
     * 新增or修改
     *
     * @param voList
     * @return
     */
    @ApiOperation("新增或修改关系")
    @OperatorLog(operation = "新增标签关联关系", operatorType = OperatorType.SYSTEM)
    @RequestMapping(value = "/addorupdate", method = RequestMethod.POST)
    public R<XiotDevTagRelVo> addTagRel(@RequestBody @Validated XiotDevTagRelVo voList) {
        List<Long> prodIds = voList.getProdIdList();
        List<Long> devIds = voList.getDevIdList();
        List<XiotDevTagRel> xiotDevTagRels = new ArrayList<>();
        //都为空则为批量修改，根据主键修改
        if (voList.getId() != null) {
            XiotDevTagRel xiotDevTagRel = BeanUtil.copyProperties(voList, XiotDevTagRel.class);
            tagRelService.saveOrUpdate(xiotDevTagRel);
            return new R<>(R.SUCCESS, "【修改】成功:", voList);
        }
        //批量新增设备标签关系
        if (devIds != null) {
            for (Long devId : devIds) {
                XiotDevTagRel vo = new XiotDevTagRel();
                vo.setDevId(devId);
                vo.setTagId(voList.getTagId());
                tagRelValidate(vo, XiotDevConstant.DEV_PERM_TYPE_DEVICE);
                xiotDevTagRels.add(vo);
            }
        }
        //批量新增产品标签关系
        if (prodIds != null) {
            for (Long prodId : prodIds) {
                XiotDevTagRel vo = new XiotDevTagRel();
                vo.setProdId(prodId);
                vo.setTagId(voList.getTagId());
                tagRelValidate(vo, XiotDevConstant.DEV_PERM_TYPE_PRODUCT);
                xiotDevTagRels.add(vo);
            }
        }
        //批量新增点位标签关系
        if (voList.getRelIdList() != null) {
            Assert.notNull(voList.getTagType(), "请传入标签类型");
            //校验是否重复
            List<String> repeat = tagRelService.validateRepeat(voList.getTagType(), voList.getTagId(), voList.getRelIdList());
            if (repeat.size() > 0)
                return new R<>(R.FAIL, CharSequenceUtil.format("标签关联relId={}已绑定指定标签tagId={},请勿重复绑定", repeat.get(0), voList.getTagId()), null);
            else {
                voList.getRelIdList().forEach(e -> {
                    XiotDevTagRel vo = new XiotDevTagRel();
                    vo.setRelId(e);
                    vo.setTagId(voList.getTagId());
                    xiotDevTagRels.add(vo);
                });

            }
        }
        tagRelService.saveOrUpdateBatch(xiotDevTagRels);
        return new R<>(R.SUCCESS, "【新增】成功:", voList);
    }

    /**
     * 检测是否重复绑定标签
     *
     * @param vo
     * @param module
     */
    private void tagRelValidate(XiotDevTagRel vo, String module) {

        try {
            if (XiotDevConstant.DEV_PERM_TYPE_PRODUCT.equals(module)) {
                int count = tagRelService.count(Wrappers.<XiotDevTagRel>lambdaQuery()
                        .eq(XiotDevTagRel::getProdId, vo.getProdId())
                        .eq(XiotDevTagRel::getTagId, vo.getTagId()));
                Assert.isTrue(count == 0, CharSequenceUtil.format("产品id={}已绑定指定标签tadId={},请勿重复绑定", vo.getProdId(), vo.getTagId()));
            } else if (XiotDevConstant.DEV_PERM_TYPE_DEVICE.equals(module)) {
                int count = tagRelService.count(Wrappers.<XiotDevTagRel>lambdaQuery()
                        .eq(XiotDevTagRel::getDevId, vo.getDevId())
                        .eq(XiotDevTagRel::getTagId, vo.getTagId()));
                Assert.isTrue(count == 0, CharSequenceUtil.format("设备id={}已绑定指定标签tadId={},请勿重复绑定", vo.getDevId(), vo.getTagId()));
            }
        } catch (BusinessException e) {
            log.error(e.toString());
            
        }

    }

    @ApiOperation("编辑标签关系")
    @OperatorLog(operation = "修改标签关联关系", operatorType = OperatorType.SYSTEM)
    @RequestMapping(value = "/updatetag", method = RequestMethod.POST)
    public R<List<XiotDevTagRel>> addTagRel(@RequestParam("tagIds") List<Long> tagIds, @RequestParam(value = "id", required = false) Long devOrProdId, @RequestParam("type") String type, String relId) {
        List<XiotDevTagRel> list = new ArrayList<>();
        if (type.equalsIgnoreCase(XiotDevConstant.DEV_PERM_TYPE_DEVICE)) {
            int tageValue = tagRelMapper.selectCount(Wrappers.<XiotDevTagRel>lambdaQuery().in(XiotDevTagRel::getTagId, tagIds).eq(XiotDevTagRel::getDevId, devOrProdId));
            if (tageValue != 0) {
                tagIds.forEach(e -> {
                    XiotDevTagRel rel = new XiotDevTagRel();
                    rel.setDevId(devOrProdId);
                    rel.setTagId(e);
                    list.add(rel);
                });
            } else {
                return new R<>(R.FAIL, "标签值重复:", list);
            }
        } else if (type.equalsIgnoreCase(XiotDevConstant.DEV_PERM_TYPE_PRODUCT)) {
            int tageValue = tagRelMapper.selectCount(Wrappers.<XiotDevTagRel>lambdaQuery().in(XiotDevTagRel::getTagId, tagIds).eq(XiotDevTagRel::getProdId, devOrProdId));
            if (tageValue == 0) {
                tagIds.forEach(e -> {
                    XiotDevTagRel rel = new XiotDevTagRel();
                    rel.setProdId(devOrProdId);
                    rel.setTagId(e);
                    list.add(rel);
                });
            } else {
                return new R<>(R.FAIL, "标签值重复:", list);
            }
        } else {
            int tageValue = tagRelMapper.selectCount(Wrappers.<XiotDevTagRel>lambdaQuery().in(XiotDevTagRel::getTagId, tagIds).eq(XiotDevTagRel::getRelId, relId));
            if (tageValue == 0) {
                tagIds.forEach(e -> {
                    XiotDevTagRel rel = new XiotDevTagRel();
                    rel.setRelId(relId);
                    rel.setTagId(e);
                    list.add(rel);
                });
            } else {
                return new R<>(R.FAIL, "标签值重复:", list);
            }
        }
        tagRelService.saveBatch(list.stream().distinct().collect(Collectors.toList()));
        return new R<>(R.SUCCESS, "【更新】成功：", list);
    }

    /**
     * 删除
     *
     * @param ids
     * @return
     */
    @ApiOperation("删除关系")
    @OperatorLog(operation = "删除标签关联关系", operatorType = OperatorType.SYSTEM)
    @RequestMapping(value = "/delete", method = RequestMethod.POST)
    public R<List<Long>> deleteTagRel(@RequestParam List<Long> ids) {
        tagRelService.removeByIds(ids);
        return new R<>(R.SUCCESS, "【删除】成功：", ids);
    }

    @RequestMapping(value = "/filter", method = RequestMethod.POST)
    @ApiOperation("过滤查询 输入ID则查询ID所有标签")
    public R<List<XiotDevTagRelVo>> filter(@RequestParam String type, String id) {
        List<XiotDevTagRelVo> filterTagList = tagRelService.getFilterTagRelList(type, id);
        if (CollectionUtils.isEmpty(filterTagList)) {
            return new R<>(filterTagList, "未查找到数据");
        }
        return new R<>(filterTagList);
    }

    @RequestMapping(value = "/getList", method = RequestMethod.POST)
    @ApiOperation("获取指定标签下的设备/点位列表")
    public R<Page> getStatus(Page<XiotDevTagRelVo> page, @RequestBody @Validated TagRelReqVo relVo) {
        if (relVo.getType().equals(XiotDevConstant.DEV_PERM_TYPE_DEVICE)) {
            QueryWrapper<XiotDevTagRel> qw = Wrappers.<XiotDevTagRel>query()
                    .eq("tag_id", relVo.getTagId())
                    .eq(relVo.getProdTypeId() != null, " prod.prod_type_id", relVo.getProdTypeId())
                    .eq(relVo.getProdId() != null, "device.prod_id", relVo.getProdId())
                    .like(StrUtil.isNotBlank(relVo.getDevName()), "device.dev_name", relVo.getDevName())
                    .eq("device.is_delete", DeviceConstant.NOT_DELETE);
            Page<XiotDevTagRelVo> voPage = tagRelMapper.getDeviceByTagId(page, qw);
            return new R<>(voPage);
        } else if ("pos".equals(relVo.getType())) {
            QueryWrapper<PsMonitorPos> query = Wrappers.query();
            query.eq("tagrel.tag_id", relVo.getTagId());
            LambdaQueryWrapper<PsMonitorPos> lambdaQw = query.lambda()
                    .and(StrUtil.isNotEmpty(relVo.getKeyword()), t -> {
                        t.like(PsMonitorPos::getPosName, relVo.getKeyword()).or().like(PsMonitorPos::getPosId, relVo.getKeyword());
                    })
                    .like(StrUtil.isNotEmpty(relVo.getPosName()), PsMonitorPos::getPosName, relVo.getPosName());
            Page<PsMonitorPosVo> voPage = posMapper.findByTagId(page,lambdaQw);
            return new R<>(voPage);
        } else return new R<>(R.FAIL, "其他type未实现", null);
    }

    @RequestMapping(value = "/getStatus", method = RequestMethod.POST)
    @ApiOperation("获取状态")
    public R<XiotDevTagStatusVo> getStatus(@RequestParam("tagId") String tagId) {
        XiotDevTagStatusVo filterTagList = tagRelService.getStatus(tagId);
        if (filterTagList == null) {
            XiotDevTagStatusVo nullVo = new XiotDevTagStatusVo();
            return new R<>(nullVo, "未查找到数据");
        }
        return new R<>(filterTagList);
    }

    @RequestMapping(value = "/getProdNameList", method = RequestMethod.POST)
    @ApiOperation("根据TagId获取产品品类")
    public R<XiotDevTagStatusVo> getProdNameList(@RequestParam("tagId") String tagId) {
        XiotDevTagStatusVo filterTagList = tagRelService.getProdNameList(tagId);
        if (filterTagList == null) {
            XiotDevTagStatusVo nullVo = new XiotDevTagStatusVo();
            return new R<>(nullVo, "未查找到数据");
        }
        return new R<>(filterTagList);
    }


//    @RequestMapping(value = "/getDev", method = RequestMethod.POST)
//    @ApiOperation("getDev")
//    public R<XiotDevDeviceDto> getDev(String devNo) {
//        XiotDevDeviceDto byNo = xiotDevDeviceMapper.findByNo ( devNo );
//        R r = new R<>();
//        r.setCode ( R.SUCCESS );
//        r.setData ( byNo);
//        return r;
//    }
}
