package com.goodyear.xiot.device.srv.client;

import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.api.FeignInterceptor;
import com.goodyear.xiot.device.api.model.dto.XiotAdminDeviceModelDataDto;
import com.goodyear.xiot.device.api.model.dto.XiotDevDeviceDto;
import com.goodyear.xiot.device.api.model.dto.XiotDevProdDto;
import com.goodyear.xiot.device.api.model.vo.XiotDevDeviceVo;
import com.goodyear.xiot.device.api.model.vo.XiotDevProdModuleDataVo;
import com.goodyear.xiot.device.api.model.vo.XiotDevProdTypeVo;
import com.goodyear.xiot.device.api.model.vo.XiotDevProdVo;
import com.goodyear.xiot.system.api.model.vo.XiotSystemDictVo;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.*;

/**
 * 〈功能概述〉<br>
 *
 * @interfacename: ISysTemRcpApi
 * @author:
 */
@FeignClient(value = "xiot-system-srv", configuration = FeignInterceptor.class)
public interface ISysTemRcpApi {

    @RequestMapping(value = "/rpc/system/dict/list")
    List<XiotSystemDictVo> getDictList (@RequestParam(value = "current", defaultValue = "0") Long current ,
                                        @RequestParam(value = "size", defaultValue = "10") Long size ,
                                        @RequestParam(value = "type", required = false) String type);
}
