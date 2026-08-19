package com.goodyear.xiot.system.srv.web.frontend.unified;

import com.goodyear.xiot.system.srv.entity.XiotSystemDataPub;
import com.goodyear.xiot.system.srv.mapper.system.XiotSystemDataPubMapper;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.system.srv.entity.XiotSystemDataPub;
import com.goodyear.xiot.system.srv.mapper.system.XiotSystemDataPubMapper;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2023/12/13 9:50
 **/
@Slf4j
@RestController
@RequestMapping("/system/unified/dataPublish")
@Api(tags = "数据推送控制器")
public class DataPubController {
    @Resource
    private XiotSystemDataPubMapper dataPubMapper;

    @RequestMapping(value = "/getAll", method = RequestMethod.GET)
    @ApiOperation("获取数据推送列表")
    public R<List<XiotSystemDataPub>> getAll() {
        List<XiotSystemDataPub> pubList = dataPubMapper.selectList(null);
        return new R<>(pubList);

    }

}
