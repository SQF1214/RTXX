package com.goodyear.xiot.system.srv.web.frontend.unified;

import com.goodyear.xiot.system.srv.web.frontend.unified.dto.server.Server;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.system.srv.web.frontend.unified.dto.server.Server;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2023/12/7 15:11
 **/
@RestController
@RequestMapping("/system/unified/monitor")
@Api(tags = "监控中心控制器")
public class MonitorController {

    @RequestMapping(value ="/center", method = RequestMethod.GET)
    @ApiOperation("获取服务器监控")
    public R<Server> monitorCenter() throws Exception {
        Server server = new Server();
        server.copyTo();
        return new R<>(server);
    }
}
