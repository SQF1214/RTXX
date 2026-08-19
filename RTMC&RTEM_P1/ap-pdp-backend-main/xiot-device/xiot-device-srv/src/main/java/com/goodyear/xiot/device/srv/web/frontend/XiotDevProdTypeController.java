package com.goodyear.xiot.device.srv.web.frontend;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Assert;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.goodyear.xiot.device.srv.base.constant.XiotDevConstant;
import com.goodyear.xiot.device.srv.base.controller.DevBaseController;
import com.goodyear.xiot.device.srv.base.dto.UserDomain;
import com.goodyear.xiot.device.srv.entity.XiotDevDevice;
import com.goodyear.xiot.device.srv.entity.XiotDevProd;
import com.goodyear.xiot.device.srv.entity.XiotDevProdType;
import com.goodyear.xiot.device.srv.service.XiotDevPermsService;
import com.goodyear.xiot.device.srv.service.XiotDevProdService;
import com.goodyear.xiot.device.srv.service.XiotDevProdTypeService;
import com.goodyear.xiot.device.srv.service.XiotDevTagService;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.utils.BeanCopyUtil;
import com.goodyear.xiot.device.api.model.constant.DeviceConstant;
import com.goodyear.xiot.device.api.model.vo.XiotDevProdTypeVo;
import com.goodyear.xiot.device.srv.base.constant.XiotDevConstant;
import com.goodyear.xiot.device.srv.base.controller.DevBaseController;
import com.goodyear.xiot.device.srv.base.dto.UserDomain;
import com.goodyear.xiot.device.srv.entity.XiotDevDevice;
import com.goodyear.xiot.device.srv.entity.XiotDevProd;
import com.goodyear.xiot.device.srv.entity.XiotDevProdType;
import com.goodyear.xiot.device.srv.service.XiotDevPermsService;
import com.goodyear.xiot.device.srv.service.XiotDevProdService;
import com.goodyear.xiot.device.srv.service.XiotDevProdTypeService;
import com.goodyear.xiot.device.srv.service.XiotDevTagService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 产品类型表 前端控制器
 *
 * @author Fredric
 * @since 2021-11-16
 */
@RestController
@RequestMapping("/dev/prodtype")
@Api(tags = "产品品类控制器")
public class XiotDevProdTypeController extends DevBaseController {

    @Resource
    private XiotDevProdTypeService prodTypeService;
    @Resource
    private XiotDevPermsService permsService;
    @Resource
    private XiotDevTagService tagService;
    @Resource
    private XiotDevProdService prodService;

    @RequestMapping(value = "/list", method = RequestMethod.POST)
    @ApiOperation("获取产品品类列表")
    public R<List<XiotDevProdTypeVo>> list(boolean isFilter, Long tagId, boolean isBound) {
        UserDomain domain = getUserDomain();
        //获取设备下的品类
        if (isFilter) {
            //获取权限列表
            List<Long> permIdList = permsService.getPermList(XiotDevConstant.DEV_PERM_TYPE_DEVICE, domain);
            if (permIdList.isEmpty()) {
                return new R<>(Collections.emptyList());
            }
            QueryWrapper<XiotDevDevice> qw = Wrappers.<XiotDevDevice>query().in("device.id", permIdList);
            if (tagId != null) {
                if (isBound) {
                    qw.eq("tagRel.tag_id", tagId);
                } else {
                    List<Long> devId = tagService.getUnbindTagDevId(tagId);
                    if (CollectionUtils.isEmpty(devId)) {
                        return new R<>(Collections.emptyList());
                    }
                    qw.in("device.id", devId);
                }
            }
            List<XiotDevProdTypeVo> prodTypeList = prodTypeService.getHaveDeviceProdType(qw);
            return new R<>(prodTypeList);
        } else {
            //获取所有品类
            List<XiotDevProdType> dtoList = prodTypeService.list();
            List<XiotDevProdTypeVo> voList
                    = BeanCopyUtil.copyListProperties(dtoList, XiotDevProdTypeVo::new);
            return new R<>(R.SUCCESS, "【获取设备类型列表】成功", voList);
        }

    }


    /**
     * 获取未绑定指定标签的产品id
     *
     * @param tagId
     * @return
     */
    private List<Long> getUnbindTagProdId(Long tagId) {
        String existsSql = String.format("SELECT 1 FROM xiot_dev_tag_rel WHERE xiot_dev_prod.prod_id IS NOT NULL AND tag_id = %d AND xiot_dev_prod.prod_id = prod_id", tagId);
        LambdaQueryWrapper<XiotDevProd> qw = Wrappers.<XiotDevProd>lambdaQuery().select(XiotDevProd::getProdId)
                .notExists(existsSql);
        List<XiotDevProd> deviceList = prodService.list(qw);
        return deviceList.stream().map(XiotDevProd::getProdId).collect(Collectors.toList());
    }

    @RequestMapping(value = "/listByUser", method = RequestMethod.POST)
    @ApiOperation("获取用户能查看的产品的产品品类")
    public R<List<XiotDevProdTypeVo>> list(Long tagId, boolean isBound) {
        //UserDomain domain = getUserDomain();
        //获取权限列表
        //List<Long> permIdList = permsService
        //        .getPermList(XiotDevConstant.DEV_PERM_TYPE_PRODUCT, domain);
        //if (permIdList.isEmpty()) {
        //    return new R<>(Collections.emptyList());
        //}
        QueryWrapper<XiotDevProd> qw = Wrappers.<XiotDevProd>query();
        if (tagId != null) {
            if (isBound) {
                qw.eq("tagrel.tag_id", tagId);
            } else {
                List<Long> prodIdList = getUnbindTagProdId(tagId);
                if (CollectionUtils.isEmpty(prodIdList)) {
                    return new R<>(Collections.emptyList());
                }
                qw.in("prod.prod_id", prodIdList);
            }
        }
        qw
                //.in("prod.prod_id", permIdList)
                .eq("prod.is_delete", DeviceConstant.NOT_DELETE)
                .eq("prod.is_standard", DeviceConstant.IS_NOT_STANDARD);

        List<XiotDevProdTypeVo> list = prodTypeService.getHaveProdProdType(qw);
        return new R<>(R.SUCCESS, "【获取设备类型列表】成功", list);
    }

    @RequestMapping(value = "/getByUserType", method = RequestMethod.POST)
    @ApiOperation("根据权限类型，获取有设备的产品类型")
    public R<List<XiotDevProdTypeVo>> getProdTypeByuserType(@RequestParam String userType, Long userId, boolean isBound) {
        Assert.isTrue(XiotDevPermsService.USER_TYPES.contains(userType), "用户类型传入错误，请检查");
        if (isBound) {
            if (userId == null) {
                return new R<>(R.FAIL, "userId不能为空", null);
            }
            List<XiotDevProdTypeVo> voList = prodTypeService.getHaveDeviceProdTypeByPerm(userType, userId);
            return new R<>(R.SUCCESS, "【获取设备类型列表】成功", voList);
        } else {
            List<Long> devIds;
            if (XiotDevConstant.DEV_PERM_TYPE_USER.equals(userType)) {
                devIds = permsService.getUserUnBindDevIds();
            } else {
                devIds = permsService.getUserGroupUnBindDevIds(userId);
            }
            if (CollectionUtils.isEmpty(devIds)) return new R<>(Collections.emptyList());
            List<XiotDevProdTypeVo> voList = prodTypeService.getProdTypeByDevIds(devIds);
            return new R<>(R.SUCCESS, "【获取设备类型列表】成功", voList);
        }
    }
}

