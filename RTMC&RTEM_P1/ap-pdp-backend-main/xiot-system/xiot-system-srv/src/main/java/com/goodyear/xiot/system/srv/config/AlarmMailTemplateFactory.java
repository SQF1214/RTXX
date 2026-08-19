package com.goodyear.xiot.system.srv.config;

import lombok.RequiredArgsConstructor;
import org.apache.commons.io.IOUtils;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class AlarmMailTemplateFactory {

    private final ResourceLoader resourceLoader;

    public String buildTemplate(String templateName, Map<String, Object> params) {
        try {
            // 从 resources/mail-template/ 目录加载模板
            Resource resource = resourceLoader.getResource("classpath:mail-template/" + templateName + ".txt");
            String template = IOUtils.toString(resource.getInputStream(), StandardCharsets.UTF_8);
            return replacePlaceholders(template, params);
        } catch (IOException e) {
            throw new RuntimeException("读取模板失败: " + templateName, e);
        }
    }

    private String replacePlaceholders(String template, Map<String, Object> params) {
        for (Map.Entry<String, Object> entry : params.entrySet()) {
            String key = "${" + entry.getKey() + "}";
            template = template.replace(key, entry.getValue() != null ? entry.getValue().toString() : "");
        }
        return template;
    }
}