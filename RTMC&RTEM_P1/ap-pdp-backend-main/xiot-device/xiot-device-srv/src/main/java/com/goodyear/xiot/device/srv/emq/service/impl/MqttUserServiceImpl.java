

package com.goodyear.xiot.device.srv.emq.service.impl;

import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.crypto.SecureUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.config.inspector.BizContext;
import com.goodyear.xiot.device.srv.config.inspector.BizContext;
import com.goodyear.xiot.device.srv.emq.entity.MqttUser;
import com.goodyear.xiot.device.srv.emq.mapper.MqttUserMapper;
import com.goodyear.xiot.device.srv.emq.service.MqttUserService;
import org.springframework.stereotype.Service;
import org.springframework.util.Assert;


/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author 余卫青
 * @since 2022-04-08
 */
@Service
public class MqttUserServiceImpl extends ServiceImpl<MqttUserMapper, MqttUser> implements MqttUserService {

    @Override
    public void addOrUpdateNormalUser(String username, String password, String salt) {
        Assert.isTrue(CharSequenceUtil.isNotBlank(username), "添加mqtt用户异常：用户名为空");
        Assert.isTrue(CharSequenceUtil.isNotBlank(password), "添加mqtt用户异常：密码不能为空");
        MqttUser user = this.getOne(Wrappers.<MqttUser>lambdaQuery().eq(MqttUser::getUsername, username));
        if (user == null) {
            user = new MqttUser();
        }
        user.setUsername(BizContext.getTenantId() + "_" + username);
        user.setPassword(password);
        user.setIsSuperuser(false);
        user.setSalt(salt == null ? "" : salt);
        String secretPwd = SecureUtil.sha256(user.getPassword() + user.getSalt());
        user.setPassword(secretPwd);
        user.insertOrUpdate();
    }

    @Override
    public void deleteMqttUser(String username) {
        remove(Wrappers.<MqttUser>lambdaQuery().eq(MqttUser::getUsername, BizContext.getTenantId() + "_" + username));
    }

    @Override
    public MqttUser getUserByUsername(String username) {
        return this.getOne(Wrappers.<MqttUser>lambdaQuery().eq(MqttUser::getUsername, username));
    }


}

