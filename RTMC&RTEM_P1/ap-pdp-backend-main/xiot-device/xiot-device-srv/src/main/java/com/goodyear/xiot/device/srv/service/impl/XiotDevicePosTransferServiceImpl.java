

package com.goodyear.xiot.device.srv.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.goodyear.xiot.device.srv.service.XiotDevicePosTransferService;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.api.model.vo.PosTransAddVo;
import com.goodyear.xiot.device.srv.config.inspector.BizContext;
import com.goodyear.xiot.device.srv.entity.XiotDevDevice;
import com.goodyear.xiot.device.srv.entity.XiotDevicePosTransfer;
import com.goodyear.xiot.device.srv.mapper.XiotDevDeviceMapper;
import com.goodyear.xiot.device.srv.mapper.XiotDevicePosTransferMapper;
import com.goodyear.xiot.device.srv.service.XiotDevicePosTransferService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;


/**
 * <p>
 * 设备点位迁移记录表 服务实现类
 * </p>
 *
 * @author 余卫青
 * @since 2024-01-03
 */
@Service
@Transactional(rollbackFor = Exception.class)
public class XiotDevicePosTransferServiceImpl extends ServiceImpl<XiotDevicePosTransferMapper, XiotDevicePosTransfer> implements XiotDevicePosTransferService {

    @Resource
    private XiotDevDeviceMapper deviceMapper;

    @Override
    public R<XiotDevicePosTransfer> create(PosTransAddVo addVo) {
        //1. 将设备绑定的点位id修改成新的id
        XiotDevDevice xiotDevDevice = deviceMapper.selectById(addVo.getDevId());
        if (xiotDevDevice == null) return new R<>(R.FAIL, "未找到指定的设备，无法进行迁移", null);
        if (xiotDevDevice.getPosId() == null) return new R<>(R.FAIL, "该设备未绑定点位信息，不需要进行迁移", null);
        if (xiotDevDevice.getPosId().equals(addVo.getTargetPosId()))
            return new R<>(R.FAIL, "迁移前后点位相同，请检查", null);
        //2. 迁移表新增一条记录
        XiotDevicePosTransfer posTransfer = new XiotDevicePosTransfer();
        posTransfer.setDevId(addVo.getDevId());
        posTransfer.setSourcePosId(xiotDevDevice.getPosId());
        posTransfer.setTargetPosId(addVo.getTargetPosId());
        posTransfer.setDescription(addVo.getDescription());
        posTransfer.setCreateBy(BizContext.getUserId());
        posTransfer.insert();
        xiotDevDevice.setPosId(addVo.getTargetPosId());
        deviceMapper.updateById(xiotDevDevice);
        return new R<>(posTransfer);
    }
}
