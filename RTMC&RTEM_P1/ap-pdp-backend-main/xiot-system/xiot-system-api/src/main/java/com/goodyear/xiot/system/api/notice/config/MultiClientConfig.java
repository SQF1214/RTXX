package com.goodyear.xiot.system.api.notice.config;

import com.goodyear.xiot.system.api.log.rpc.ISystemLogRpcApi;
import com.goodyear.xiot.system.api.notice.rpc.INoticeConfigRpcApi;
import com.goodyear.xiot.system.api.notice.rpc.INoticeRpcApi;
import com.goodyear.xiot.system.api.notice.rpc.INoticeTemplateRpcApi;
import feign.Client;
import feign.Contract;
import feign.Feign;
import feign.codec.Decoder;
import feign.codec.Encoder;
import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.cloud.openfeign.FeignClientsConfiguration;
import org.springframework.context.annotation.Import;

/**
 * Feign配置类，负责实例化所需要的伪客户端
 */
@Import(FeignClientsConfiguration.class)
public class MultiClientConfig {

    private INoticeRpcApi noticeRpcApi;
    private INoticeConfigRpcApi noticeConfigRpcApi;
    private INoticeTemplateRpcApi noticeTemplateRpcApi;
    private ISystemLogRpcApi systemLogRpcApi;

    @Autowired // NOSONAR
    public MultiClientConfig(Decoder decoder, Encoder encoder, Client client, Contract contract) {
        this.noticeRpcApi = Feign.builder().client(client)
                .encoder(encoder)
                .decoder(decoder)
                .contract(contract)
                .target(INoticeRpcApi.class, "http://noticeFeignClient");

        this.noticeConfigRpcApi = Feign.builder().client(client)
                .encoder(encoder)
                .decoder(decoder)
                .contract(contract)
                .target(INoticeConfigRpcApi.class, "http://noticeConfigRpcFeignClient");

        this.noticeTemplateRpcApi = Feign.builder().client(client)
                .encoder(encoder)
                .decoder(decoder)
                .contract(contract)
                .target(INoticeTemplateRpcApi.class, "http://noticeTemplateFeignClient");

        this.systemLogRpcApi = Feign.builder().client(client)
                .encoder(encoder)
                .decoder(decoder)
                .contract(contract)
                .target(ISystemLogRpcApi.class, "http://systemLogRpcFeignClient");
    }
}
