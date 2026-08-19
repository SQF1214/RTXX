package com.goodyear.xiot.device.srv.web.frontend;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.goodyear.xiot.alarm.api.model.vo.PmSettingVo;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.device.srv.entity.*;
import com.goodyear.xiot.device.srv.mapper.PmSettingMapper;
import com.goodyear.xiot.device.srv.service.PmSettingService;
import com.goodyear.xiot.system.api.model.constant.SystemErrorCodeEnum;
import com.goodyear.xiot.system.api.operatorLog.OperatorLog;
import com.goodyear.xiot.system.api.operatorLog.OperatorType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import javax.annotation.Resource;
import java.text.DecimalFormat;
import java.time.Duration;
import java.time.LocalDate;

/**
 * <p>
 * 运维时间设置
 * </p>
 *
 */
@Slf4j
@RestController
@RequestMapping("/pmSetting")
public class PmSettingController {

    @Resource
    private PmSettingService pmSettingService;
    @Resource
    private PmSettingMapper pmSettingMapper;

    /**
     * 根据ID获取运维时间设置
     */
    @GetMapping("/{id}")
    public R<PmSetting> getPmSettingById(@PathVariable Long id) {
        PmSetting pmSetting = pmSettingService.getById(id);
        return new R<>(pmSetting);
    }

    /**
     * 新增或修改运维时间设置
     */
    @OperatorLog(operation = "新增或修改运维时间设置", operatorType = OperatorType.SYSTEM)
    @PostMapping("/add")
    public R addPmSetting(@RequestBody PmSetting pmSetting) {
        if(pmSetting.getStartTime()==null | pmSetting.getEndTime()==null){
            throw new BusinessException(SystemErrorCodeEnum.SYS_ILLEGAL_OPERATION
                    .setMsg("请检查运维时间"));
        }
        System.out.println(pmSetting.getStartTime().toLocalDate());
        System.out.println(pmSetting.getEndTime().toLocalDate());
        if(!pmSetting.getStartTime().toLocalDate().toString().equals(pmSetting.getEndTime().toLocalDate().toString())){
            throw new BusinessException(SystemErrorCodeEnum.SYS_ILLEGAL_OPERATION
                    .setMsg("不能跨天设置运维时间段"));
        }
        pmSetting.setPmDate(pmSetting.getStartTime().toLocalDate());
        long totalSeconds = Duration.between(pmSetting.getStartTime(),pmSetting.getEndTime()).toMinutes();
        DecimalFormat df = new DecimalFormat("0.00");
        pmSetting.setPmNum(Double.parseDouble(df.format((double)totalSeconds/60L)));
        if(pmSetting.getPmNum()>24 || pmSetting.getPmNum()<0){
            throw new BusinessException(SystemErrorCodeEnum.SYS_ILLEGAL_OPERATION
                    .setMsg("设置的运维时间数据超出范围0-24，请检查"));
        }
        int i = 0;
        if(pmSetting.getId() != null && pmSetting.getId() > 0){//修改
            i = pmSettingService.count(new LambdaQueryWrapper<PmSetting>()
                    .eq(PmSetting::getPmDate, pmSetting.getPmDate()).ne(PmSetting::getId, pmSetting.getId()));
            if(i > 0) {
                throw new BusinessException(SystemErrorCodeEnum.SYS_ILLEGAL_OPERATION
                        .setMsg("该日期已设置运维时间，请检查"));
            }
        }else{//新增
            i = pmSettingService.count(new LambdaQueryWrapper<PmSetting>()
                    .eq(PmSetting::getPmDate, pmSetting.getPmDate()));
            if(i > 0){
                throw new BusinessException(SystemErrorCodeEnum.SYS_ILLEGAL_OPERATION
                        .setMsg("该日期已设置运维时间，请检查"));
            }
        }
        pmSettingService.saveOrUpdate(pmSetting);
        R r = new R();
        r.setCode(R.SUCCESS);
        return r;
    }


    /**
     * 删除运维时间设置
     */
    @OperatorLog(operation = "删除运维时间设置", operatorType = OperatorType.SYSTEM)
    @GetMapping("/delete/{id}")
    public R deletePmSetting(@PathVariable Long id) {
        pmSettingService.removeById(id);
        R r = new R();
        r.setCode(R.SUCCESS);
        return r;
    }

    /**
     * 获取运维时间设置列表
     *
     * @param pmsVo
     * @return
     */
    @RequestMapping(value = "/page", method = RequestMethod.POST)
    public R<Page<PmSetting>> page(@RequestBody PmSettingVo pmsVo,
                                  @RequestParam(value = "current", defaultValue = "0") Long current,
                                  @RequestParam(value = "size", defaultValue = "10") Long size) {

        Page<PmSetting> page = new Page<>();
        page.setCurrent(current);
        page.setSize(size);

        page = pmSettingMapper.pagePmSetting(page,pmsVo);
        return new R<>(page);
    }



}