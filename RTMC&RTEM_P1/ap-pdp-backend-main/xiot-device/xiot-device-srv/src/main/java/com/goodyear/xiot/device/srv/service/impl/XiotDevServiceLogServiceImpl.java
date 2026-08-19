package com.goodyear.xiot.device.srv.service.impl;

import cn.hutool.core.text.CharSequenceUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.com.protocal.message.service.ServiceCallMessage;
import com.goodyear.xiot.device.api.model.constant.DeviceConstant;
import com.goodyear.xiot.device.api.model.constant.MetaDataConstant;
import com.goodyear.xiot.device.api.model.dto.ctrl.XiotDevSrvCallReplyDto;
import com.goodyear.xiot.device.srv.base.constant.XiotDevConstant;
import com.goodyear.xiot.device.srv.config.inspector.BizContext;
import com.goodyear.xiot.device.srv.entity.XiotDevServiceLog;
import com.goodyear.xiot.device.srv.mapper.XiotDevServiceLogMapper;
import com.goodyear.xiot.device.srv.service.XiotDevServiceLogService;
import com.goodyear.xiot.device.srv.util.ProdUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.List;


/**
 * <p>
 * 服务调用记录表 服务实现类
 * </p>
 *
 * @author 余卫青
 * @since 2022-03-04
 */
@Service
@Transactional(rollbackFor = Exception.class)
@Slf4j
public class XiotDevServiceLogServiceImpl extends ServiceImpl<XiotDevServiceLogMapper, XiotDevServiceLog> implements XiotDevServiceLogService {
    @Resource
    private ProdUtils prodUtils;

    @Override
    public boolean successRecord(XiotDevSrvCallReplyDto replyDto) {
        String modelKey = XiotDevConstant.getRedisProdModel(replyDto.getTenantId(), replyDto.getProductNo());
        List<JSONObject> modelService = prodUtils.getModelService(replyDto.getTenantId(), replyDto.getProductNo());
        if (CollectionUtils.isEmpty(modelService)) {
            log.warn(CharSequenceUtil.format("【服务调用】：redis指定{}的物模型的服务为空，日志记录失败", modelKey));
        }
        for (JSONObject service : modelService) {
            if (service.getString(MetaDataConstant.MODEL_METRIC).equals(replyDto.getServiceId())) {
                XiotDevServiceLog logDto = new XiotDevServiceLog();
                logDto.setTraceId(replyDto.getMessageId());
                String response = CollectionUtils.isEmpty(replyDto.getContent()) ? null : JSON.toJSONString(replyDto.getContent());
                if (CharSequenceUtil.isNotBlank(response)) {
                    logDto.setOutputData(response);
                }
                logDto.setType(DeviceConstant.SERVICE_LOG_NORMAL_COMPLETE_TYPE);
                logDto.setCompleteTime(LocalDateTime.now());
                logDto.updateById();
                log.debug(CharSequenceUtil.format("【服务调用】：日志记录成功，log={}", logDto));
                return true;
            }
        }
        log.warn(CharSequenceUtil.format("【服务调用】：redis中{}的物模型的服务未找到sign={}的服务，日志记录失败", modelKey, replyDto.getServiceId()));
        return false;
    }

    @Override
    public boolean failRecord(ServiceCallMessage callMessage, String failResp) {
        String modelKey = XiotDevConstant.getRedisProdModel(callMessage.getTenantId(), callMessage.getProductNo());
        List<JSONObject> modelService = prodUtils.getModelService(callMessage.getTenantId(), callMessage.getProductNo());
        if (CollectionUtils.isEmpty(modelService)) {
            log.warn(CharSequenceUtil.format("【服务调用】：redis指定{}的物模型的服务为空，日志记录失败", modelKey));
        }
        for (JSONObject service : modelService) {
            if (service.getString(MetaDataConstant.MODEL_METRIC).equals(callMessage.getServiceId())) {
                XiotDevServiceLog logDto = new XiotDevServiceLog();
                logDto.setTraceId(callMessage.getMessageId());
                logDto.setRemark(failResp);
                logDto.setType(DeviceConstant.SERVICE_LOG_ERROR_COMPLETE_TYPE);
                logDto.setCompleteTime(LocalDateTime.now());
                logDto.updateById();
                log.debug(CharSequenceUtil.format("【服务调用】：日志记录成功，log={}", logDto));
                return true;
            }
        }
        log.warn(CharSequenceUtil.format("【服务调用】：redis中{}的物模型的服务未找到sign={}的服务，日志记录失败", modelKey, callMessage.getServiceId()));
        return false;
    }
    @Resource(name = "redisStringTemplate")
    private RedisTemplate<String, String> redisTemplate;

    @Override
    public R<String> getFxStatus() {
        String closeStatus = "已关闭";
        String redisKey = XiotDevConstant.getFxStatus(BizContext.getTenantIdAsString());
        String s = redisTemplate.opsForValue().get(redisKey);
        if (s == null) redisTemplate.opsForValue().set(redisKey, closeStatus);
        return new R<>(redisTemplate.opsForValue().get(redisKey));
    }


}
