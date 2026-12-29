package com.dianshang.web.init;

import com.dianshang.domain.mapper.SysUserMapper;
import com.dianshang.service.demo.DemoDataService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * 首次启动（用户表为空）时自动初始化演示数据
 */
@Component
public class DemoDataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataInitializer.class);

    private final SysUserMapper sysUserMapper;
    private final DemoDataService demoDataService;

    public DemoDataInitializer(SysUserMapper sysUserMapper, DemoDataService demoDataService) {
        this.sysUserMapper = sysUserMapper;
        this.demoDataService = demoDataService;
    }

    @Override
    public void run(ApplicationArguments args) {
        Long count = sysUserMapper.selectCount(null);
        if (count != null && count > 0) {
            return;
        }
        try {
            demoDataService.resetDemoData();
            log.info("首次启动：已初始化演示数据（账号 boss / purchaser / warehouse / finance，密码 123456）");
        } catch (Exception e) {
            log.warn("初始化演示数据失败（可能尚未导入 1688 数据）：{}", e.getMessage());
        }
    }
}
