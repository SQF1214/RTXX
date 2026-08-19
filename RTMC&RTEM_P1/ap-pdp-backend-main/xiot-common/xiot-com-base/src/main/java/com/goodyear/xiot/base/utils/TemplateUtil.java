package com.goodyear.xiot.base.utils;

import freemarker.cache.StringTemplateLoader;
import freemarker.template.Configuration;
import freemarker.template.Template;
import freemarker.template.TemplateException;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.io.StringWriter;
import java.util.Map;

/**
 * @Author: xiaoyang
 * @Date: 2019/5/16 17:19
 */
@Slf4j
public class TemplateUtil {

    public static String getStringByTemplate(String templateContent, Map<String, String> map) {

        Configuration cfg = new Configuration();
        StringTemplateLoader stringLoader = new StringTemplateLoader();
        stringLoader.putTemplate("myTemplate", templateContent);

        cfg.setTemplateLoader(stringLoader);
        StringWriter writer = new StringWriter();

        Template template = null;
        try {
            template = cfg.getTemplate("myTemplate", "utf-8");
            template.process(map, writer);
        } catch (TemplateException e) {
            log.error(e.getMessage());
        } catch (IOException e) {
            log.error(e.getMessage());
        }
        return writer.toString();
    }
}