

package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.service.XiotDevShareService;
import com.goodyear.xiot.device.srv.entity.XiotDevShare;
import com.goodyear.xiot.device.srv.mapper.XiotDevShareMapper;
import com.goodyear.xiot.device.srv.service.XiotDevShareService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;


/**
 * <p>
 * http接口共享表 服务实现类
 * </p>
 *
 * @author 余卫青
 * @since 2023-12-08
 */
@Service
@Transactional(rollbackFor = Exception.class)
public class XiotDevShareServiceImpl extends ServiceImpl<XiotDevShareMapper, XiotDevShare> implements XiotDevShareService {

    @Override
    public Map<String, XiotDevShare> getShareSecret() {
        LambdaQueryWrapper<XiotDevShare> qw = Wrappers.<XiotDevShare>lambdaQuery().select(XiotDevShare::getPath, XiotDevShare::getIsSecret, XiotDevShare::getSecret)
                .eq(XiotDevShare::getIsSecret,1).isNotNull(XiotDevShare::getSecret);
        List<XiotDevShare> list = list(qw);
        Map<String, XiotDevShare> result = new HashMap<>();
        for (XiotDevShare xiotDevShare : list) {
            result.put(xiotDevShare.getPath(), xiotDevShare);
        }
        return result;
    }
}
