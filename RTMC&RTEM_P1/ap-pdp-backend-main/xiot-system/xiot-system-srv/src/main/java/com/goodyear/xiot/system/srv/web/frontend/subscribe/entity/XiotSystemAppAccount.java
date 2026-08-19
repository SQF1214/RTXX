package com.goodyear.xiot.system.srv.web.frontend.subscribe.entity;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;
import lombok.extern.slf4j.Slf4j;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * <p>
 * 应用平台账号信息。订阅用
 * </p>
 *
 * @author goodyear
 * @since 2020-08-28
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@Slf4j
public class XiotSystemAppAccount extends Model<XiotSystemAppAccount> {

    private static final long serialVersionUID = 1L;

    private static final String ACCOUNT_KEY="account";
    private static final String PASSWORD_KEY="password";

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private Long appId;

    /**
     * 平台
     */
    private String platform;

    /**
     * 账号信息json
     */
    private String accountinfo;


    @Override
    protected Serializable pkVal() {
        return this.id;
    }


    public String getAccount(){
        if (platform.equals("mqtt")){
            try {
                JSONObject jsonObject= (JSONObject) JSONObject.parse(accountinfo);
                return (String) jsonObject.get(ACCOUNT_KEY);
            }catch (Exception e){
                log.error("获取app账号出错:"+e.getLocalizedMessage());
            }
        }
        return "";
    }
    public String getPassword(){
        if (platform.equals("mqtt")){
            try {
                JSONObject jsonObject= (JSONObject) JSONObject.parse(accountinfo);
                return (String) jsonObject.get(PASSWORD_KEY);
            }catch (Exception e){
                log.error("获取app账号出错:"+e.getLocalizedMessage());
            }
        }
        return "";
    }


    public void setMqttAccountInfo(String account,String password){
        Map<String,String> map=new HashMap<>();
        map.put(ACCOUNT_KEY,account);
        map.put(PASSWORD_KEY,password);
        this.accountinfo=JSON.toJSONString(map);
    }



}
