package com.goodyear.xiot.device.srv.web.frontend;


import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.goodyear.xiot.device.srv.entity.XiotDevShare;
import com.goodyear.xiot.device.srv.service.XiotDevShareService;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.utils.BeanCopyUtil;
import com.goodyear.xiot.device.api.model.vo.XiotDevShareVo;
import com.goodyear.xiot.device.srv.entity.XiotDevShare;
import com.goodyear.xiot.device.srv.service.XiotDevShareService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * @author 余卫青
 * @since 2023-12-08
 */
@RestController
@RequestMapping("/dev/shareHttp")
@Api(tags = "数据共享控制器")
public class XiotDevShareController {
    @Resource
    private XiotDevShareService shareService;

    @ApiOperation("获取所有共享的http列表")
    @GetMapping("/getAll")
    public R<List<XiotDevShareVo>> getAllShareApi() {
        List<XiotDevShare> list = shareService.list();
        List<XiotDevShareVo> shareVoList = BeanCopyUtil.copyListProperties(list, XiotDevShareVo::new);
        return new R<>(shareVoList);
    }

    @ApiOperation("接口开启加密")
    @GetMapping("/startCrypto")
    public R<String> startCrypto(@RequestParam Long id, @RequestParam String password) {
        shareService.update(Wrappers.<XiotDevShare>lambdaUpdate().set(XiotDevShare::getIsSecret, 1).set(XiotDevShare::getSecret, password).eq(XiotDevShare::getId, id));
        return new R<>("接口激活加密成功");

    }

    @ApiOperation("接口关闭加密")
    @GetMapping("/closeCrypto")
    public R<String> closeCrypto(@RequestParam Long id) {
        shareService.update(Wrappers.<XiotDevShare>lambdaUpdate().set(XiotDevShare::getIsSecret, 0).set(XiotDevShare::getSecret, null).eq(XiotDevShare::getId, id));
        return new R<>("接口关闭加密成功");

    }


}
