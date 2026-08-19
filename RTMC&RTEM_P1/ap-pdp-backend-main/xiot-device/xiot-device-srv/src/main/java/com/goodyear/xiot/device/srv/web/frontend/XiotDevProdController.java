package com.goodyear.xiot.device.srv.web.frontend;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Assert;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.device.srv.base.constant.XiotDevConstant;
import com.goodyear.xiot.device.srv.base.controller.DevBaseController;
import com.goodyear.xiot.device.srv.base.dto.UserDomain;
import com.goodyear.xiot.device.srv.config.inspector.BizContext;
import com.goodyear.xiot.device.srv.entity.XiotDevDevice;
import com.goodyear.xiot.device.srv.entity.XiotDevProd;
import com.goodyear.xiot.device.srv.entity.XiotDevProdModel;
import com.goodyear.xiot.device.srv.service.XiotDevPermsService;
import com.goodyear.xiot.device.srv.service.XiotDevProdModelService;
import com.goodyear.xiot.device.srv.service.XiotDevProdService;
import com.goodyear.xiot.device.srv.service.XiotDevTagService;
import com.goodyear.xiot.device.srv.util.ProdUtils;
import com.goodyear.xiot.system.api.operatorLog.OperatorLog;
import com.goodyear.xiot.system.api.operatorLog.OperatorType;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.utils.BeanCopiers;
import com.goodyear.xiot.device.api.model.constant.DeviceConstant;
import com.goodyear.xiot.device.api.model.dto.XiotDevProdDto;
import com.goodyear.xiot.device.api.model.vo.ProdAddVo;
import com.goodyear.xiot.device.api.model.vo.XiotDevProdModelVo;
import com.goodyear.xiot.device.api.model.vo.XiotDevProdVo;
import com.goodyear.xiot.device.api.validate.InsertValidate;
import com.goodyear.xiot.device.api.validate.UpdateValidate;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;


/**
 * 产品表 前端控制器
 * 接口如下：
 * 1、获取标准设备列表及物模型
 * 2、获取用户/租户设备列表及物模型
 * 3、添加产品物模型（基于标准或其他）
 *
 * @author Fredric
 * @since 2021-11-16
 */
@Slf4j
@RestController
@RequestMapping("/dev/prod")
@Api(tags = "产品控制器")
public class XiotDevProdController extends DevBaseController {

    @Resource
    private XiotDevProdService prodService;
    @Resource
    private XiotDevPermsService permsService;
    @Resource
    private XiotDevProdModelService prodModelService;
    @Resource
    private XiotDevTagService tagService;
    @Resource
    private ProdUtils prodUtils;


    @RequestMapping(value = "/add", method = RequestMethod.POST)
    @ApiOperation("添加产品")
    @OperatorLog(operation = "创建新的设备类型", operatorType = OperatorType.SYSTEM)
    public R<XiotDevProd> addProd(@RequestBody @Validated({InsertValidate.class}) ProdAddVo prodAddVo) {
        XiotDevProd prodDto;
        if (prodAddVo.getStdProdId() != null) {
            prodDto = prodService.addProductWithStdModel(prodAddVo.getStdProdId(), prodAddVo, prodAddVo.getStorePolicy());
        } else {
            prodDto = prodService.addProduct(prodAddVo);
            //初始化物模型
            XiotDevProdModelVo initProdModel = prodModelService.getInitProdModel(prodDto.getProdId(), prodDto.getProdNo(), prodAddVo.getStorePolicy());
            prodModelService.addProdModel(initProdModel, prodDto.getProdNo());
        }
        return new R<>(R.SUCCESS, "【新增产品】成功", prodDto);
    }

    @RequestMapping(value = "/update", method = RequestMethod.POST)
    @ApiOperation("修改产品")
    @OperatorLog(operation = "修改设备类型", operatorType = OperatorType.SYSTEM)
    public R<XiotDevProd> updateProd(@RequestBody @Validated({UpdateValidate.class}) ProdAddVo prodUpdateVo) {
        XiotDevProd prodDto = new XiotDevProd();
        prodDto.setProdId(prodUpdateVo.getProdId());
        prodDto.setProdCompany(prodUpdateVo.getProdCompany());
        prodDto.setProdName(prodUpdateVo.getProdName());
        prodDto.setIconPath(prodUpdateVo.getIconPath());
        prodDto.setRemark(prodUpdateVo.getRemark());
        prodDto.setHeart(prodUpdateVo.getHeart());
        prodDto.setProtocolId(prodUpdateVo.getProtocolId());
        prodService.updateById(prodDto);
        return new R<>(R.SUCCESS, "【更新产品】成功", prodDto);
    }

    @RequestMapping(value = "/delete", method = RequestMethod.POST)
    @ApiOperation("删除产品")
    @OperatorLog(operation = "删除设备类型", operatorType = OperatorType.SYSTEM)
    public R<Long> deleteProd(@RequestParam("prodId") Long prodId) {
        prodService.deleteProduct(prodId);
        return new R<>(R.SUCCESS, "【删除产品】成功", prodId);
    }

    @RequestMapping(value = "/get", method = RequestMethod.POST)
    @ApiOperation("获取产品")
    public R<XiotDevProdVo> getProd(@RequestParam("prodId") Long prodId) {
        XiotDevProdDto byId = prodService.findById(prodId);
        XiotDevProdVo prodVO = new XiotDevProdVo();
        BeanUtils.copyProperties(byId, prodVO);
        String storagePolicy = prodUtils.getStoragePolicy(BizContext.getTenantIdAsString(), prodVO.getProdNo());
        prodVO.setStorePolicy(storagePolicy);
        return new R<>(prodVO);
    }

    @RequestMapping(value = "/list", method = RequestMethod.POST)
    @ApiOperation("获取产品列表")
    public R<IPage<XiotDevProdVo>> listProd(@RequestParam Long current, @RequestParam Long size, @RequestBody XiotDevProdVo xiotDevProdVo) {
        UserDomain domain = getUserDomain();
        Page<XiotDevProdVo> page = prodService.pageProd(new Page<>(current, size), xiotDevProdVo, domain);
        return new R<>(page);
    }

    @RequestMapping(value = "/getByProdTypeId", method = RequestMethod.POST)
    @ApiOperation("根据品类id 获取产品,isFilter=true代表只查询有设备的产品")
    public R<List<XiotDevProdVo>> getByProdTypeId(@RequestParam Long prodTypeId, boolean isFilter, Long tagId, boolean isBound) {
        UserDomain domain = getUserDomain();
        List<XiotDevProdVo> result;
        if (isFilter) {
            List<Long> permIdList = permsService.getPermList(XiotDevConstant.DEV_PERM_TYPE_DEVICE, domain);
            if (permIdList.isEmpty()) {
                return new R<>(Collections.emptyList());
            }
            QueryWrapper<XiotDevDevice> qw = Wrappers.<XiotDevDevice>query().in("device.id", permIdList).eq("device.is_delete", DeviceConstant.NOT_DELETE);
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
            result = prodService.getHaveDeviceProd(qw, prodTypeId);
        } else {
            //List<Long> permIdList = permsService.getPermList(XiotDevConstant.DEV_PERM_TYPE_PRODUCT, domain);
            //if (permIdList.isEmpty()) {
            //    return new R<>(Collections.emptyList());
            //}
            LambdaQueryWrapper<XiotDevProd> eq = Wrappers.<XiotDevProd>lambdaQuery().eq(XiotDevProd::getProdTypeId, prodTypeId);
            //.in(XiotDevProd::getProdId, permIdList);
            List<XiotDevProd> list = prodService.list(eq);
            result = BeanCopiers.copyWithCollection(list, XiotDevProdVo::new);
        }
        return new R<>(result);
    }

    @RequestMapping(value = "/getByUserType", method = RequestMethod.POST)
    @ApiOperation("根据权限类型，获取有设备的产品")
    public R<List<XiotDevProdVo>> getProdTypeByuserType(@RequestParam String userType, Long userId, boolean isBound, @RequestParam Long prodTypeId) {
        Assert.isTrue(XiotDevPermsService.USER_TYPES.contains(userType), "用户类型传入错误，请检查");
        if (isBound) {
            if (userId == null) {
                return new R<>(R.FAIL, "userId不能为空", null);
            }
            List<XiotDevProdVo> voList = prodService.getHaveDeviceProdByPerms(userType, userId, prodTypeId);
            return new R<>(voList);
        } else {
            List<Long> devIds;
            if (XiotDevConstant.DEV_PERM_TYPE_USER.equals(userType)) {
                devIds = permsService.getUserUnBindDevIds();
            } else {
                devIds = permsService.getUserGroupUnBindDevIds(userId);
            }
            List<XiotDevProdVo> voList = prodService.getProdByDevId(devIds, prodTypeId);
            return new R<>(voList);
        }

    }

    @RequestMapping(value = "/pageStandard", method = RequestMethod.POST)
    @ApiOperation("获取标准产品列表")
    public R<Page<XiotDevProdVo>> getStandard(@RequestParam Long current, @RequestParam Long size, Long prodTypeId, String prodName) {
        Page<XiotDevProdVo> result = prodService.pageStandard(new Page<>(current, size), prodTypeId, prodName);
        return new R<>(result);
    }

    @RequestMapping(value = "/standardDetail", method = RequestMethod.POST)
    @ApiOperation("获取标准产品详情")
    public R<XiotDevProdVo> getStandardDetail(@RequestParam Long id) {
        XiotDevProdVo prodVo = prodService.getStandardProdById(id);
        return new R<>(prodVo);

    }

    @RequestMapping(value = "/addmodel", method = RequestMethod.POST)
    @ApiOperation("添加物模型")
    @OperatorLog(operation = "修改物模型", operatorType = OperatorType.SYSTEM)
    public R<XiotDevProdModel> addProdModel(@RequestBody @Validated({InsertValidate.class}) XiotDevProdModelVo xiotDevProdModelVo) {
        prodUtils.validateProduct(xiotDevProdModelVo.getProdId());
        XiotDevProdModel prodModel = prodModelService.getLatestProdModel(xiotDevProdModelVo.getProdId());
        if (prodModel == null) return new R<>(R.FAIL, "系统错误：未找到初始物模型", null);
        String newMetaStr = ProdUtils.copyProfiles(prodModel.getProdModel(), xiotDevProdModelVo.getProdModel());
        xiotDevProdModelVo.setProdModel(newMetaStr);
        String prodNo = prodService.getById(xiotDevProdModelVo.getProdId()).getProdNo();
        XiotDevProdModel modelDto = prodModelService.addProdModel(xiotDevProdModelVo, prodNo);
        return new R<>(R.SUCCESS, "【新增产品物模型】成功", modelDto);
    }

    @RequestMapping(value = "/listmodel", method = RequestMethod.POST)
    @ApiOperation("获取产品物模型历史版本")
    public R<List<XiotDevProdModel>> listProdModel(@RequestParam("prodId") Long prodId) {
        List<XiotDevProdModel> list = prodModelService.list(Wrappers.<XiotDevProdModel>lambdaQuery().eq(XiotDevProdModel::getProdId, prodId));
        return new R<>(list);
    }

    @RequestMapping(value = "/getmodel", method = RequestMethod.POST)
    @ApiOperation("获取当前产品物模型")
    public R<XiotDevProdModel> getProdModel(@RequestParam("prodId") Long prodId) {
        XiotDevProdModel prodModel = prodModelService.getLatestProdModel(prodId);
        return prodModel != null ? new R<>(prodModel) : new R<>(R.FAIL, "未找到物模型", null);
    }


}
