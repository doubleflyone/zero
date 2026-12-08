package com.example.inspection.config;

import com.example.inspection.model.InspectionItem;
import com.example.inspection.model.User;
import com.example.inspection.mapper.InspectionItemMapper;
import com.example.inspection.mapper.UserMapper;
import com.example.inspection.util.PasswordEncoderUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;

import java.util.Arrays;
import java.util.List;

@Configuration
public class DataInitializer {
    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserMapper userMapper;
    private final InspectionItemMapper itemMapper;
    private final PasswordEncoderUtil passwordEncoderUtil;
    private final String initialAdminPassword;

    @Autowired
    public DataInitializer(UserMapper userMapper,
                           InspectionItemMapper itemMapper,
                           PasswordEncoderUtil passwordEncoderUtil,
                           @Value("${app.admin.initial-password:}") String initialAdminPassword) {
        this.userMapper = userMapper;
        this.itemMapper = itemMapper;
        this.passwordEncoderUtil = passwordEncoderUtil;
        this.initialAdminPassword = initialAdminPassword == null ? "" : initialAdminPassword;
    }

    @Bean
    @Order(1)
    public CommandLineRunner initData() {
        return args -> {
            // 初始化管理员账号（密码已加密）
            var existingAdmin = userMapper.findByUsername("admin");
            if (existingAdmin.isEmpty() && !initialAdminPassword.isBlank()) {
                User admin = new User();
                admin.setUsername("admin");
                admin.setName("管理员");
                admin.setPassword(passwordEncoderUtil.encode(initialAdminPassword));
                admin.setRole("admin");
                admin.setStatus("active");
                userMapper.insert(admin);
                log.info("管理员账号初始化成功，请妥善保管 ADMIN_INITIAL_PASSWORD");
            } else if (existingAdmin.isEmpty()) {
                log.warn("未设置 ADMIN_INITIAL_PASSWORD，已跳过默认管理员创建");
            } else if (!initialAdminPassword.isBlank()
                    && passwordEncoderUtil.matches("123", existingAdmin.get().getPassword())) {
                User admin = existingAdmin.get();
                admin.setPassword(passwordEncoderUtil.encode(initialAdminPassword));
                userMapper.update(admin);
                log.info("已使用 ADMIN_INITIAL_PASSWORD 替换旧版默认管理员密码");
            }

            // 如果巡检项表为空，仅初始化模板数据，不触碰任何已有用户数据。
            if (itemMapper.count() == 0) {

                // FY-2G / FY-2H 共用同一套巡检项（对应文档表一）
                for (String sat : Arrays.asList("FY-2G", "FY-2H")) {
                    int cat = 0;
                    createCategoryItems(sat, "时统", cat++,
                            Arrays.asList("时统时间检查", "时统主机页面各指示状态"), "select");
                    createMixedCategoryItems(sat, "天线", cat++, Arrays.asList(
                            new String[]{"天线状态", "select"},
                            new String[]{"天线方位驱动电机", "select"},
                            new String[]{"天线俯仰驱动电机", "select"},
                            new String[]{"天线方位角度", "text"},
                            new String[]{"天线俯仰角度", "text"},
                            new String[]{"天线塔基温度", "text"},
                            new String[]{"天线塔基湿度", "text"},
                            new String[]{"天线 AGC-A", "text"},
                            new String[]{"天线 AGC-B", "text"},
                            new String[]{"天线电平值曲线", "select"},
                            new String[]{"下行信号频谱监视", "select"}));
                    createMixedCategoryItems(sat, "RT分系统", cat++, Arrays.asList(
                            new String[]{"RT 分系统设备", "select"},
                            new String[]{"信道监控", "select"},
                            new String[]{"输出功率", "text"},
                            new String[]{"反射功率", "text"},
                            new String[]{"调制器组在线", "ab"},
                            new String[]{"图像DPS、DPL", "ab"},
                            new String[]{"图像输出", "select"},
                            new String[]{"测控在线", "ab"}));
                    createCategoryItems(sat, "测距", cat++,
                            Arrays.asList("设备状态", "频谱状态", "作业结果"), "select");
                    createCategoryItems(sat, "S/DB文件", cat++,
                            Arrays.asList("S/DB 文件", "服务器硬盘状态"), "select");
                    createCategoryItems(sat, "业务运行", cat++,
                            Arrays.asList("乌兰察布业务运行是否正常（若有异常请备注故障情况）"), "select");
                }

                // FY-4A（对应文档表二左侧）
                {
                    int cat = 0;
                    createCategoryItems("FY-4A", "时统", cat++,
                            Arrays.asList("时统监控与B码解调时间一致?", "时统主机各指示"), "select");
                    createMixedCategoryItems("FY-4A", "天线", cat++, Arrays.asList(
                            new String[]{"天线状态", "select"},
                            new String[]{"天线方位驱动电机", "select"},
                            new String[]{"天线俯仰驱动电机", "select"},
                            new String[]{"天线方位角度", "text"},
                            new String[]{"天线俯仰角度", "text"},
                            new String[]{"天线塔基温度", "text"},
                            new String[]{"天线塔基湿度", "text"},
                            new String[]{"误差示波器", "select"},
                            new String[]{"天线 X-AGC-A", "text"},
                            new String[]{"天线 X-AGC-B", "text"},
                            new String[]{"天线 S-AGC-A", "text"},
                            new String[]{"天线 S-AGC-B", "text"}));
                    createMixedCategoryItems("FY-4A", "信道", cat++, Arrays.asList(
                            new String[]{"遥测待发指令数", "text"},
                            new String[]{"信道监控", "select"},
                            new String[]{"输出功率", "text"},
                            new String[]{"反射功率", "text"},
                            new String[]{"解调器 Eb/n0", "text"}));
                    createCategoryItems("FY-4A", "测控", cat++,
                            Arrays.asList("测控(是否报警)"), "ab");
                    createCategoryItems("FY-4A", "测距", cat++,
                            Arrays.asList("设备状态", "时间表", "任务执行情况"), "select");
                    createCategoryItems("FY-4A", "定轨", cat++,
                            Arrays.asList("残差", "告警信息", "在线状态"), "select");
                    createCategoryItems("FY-4A", "OMS", cat++,
                            Arrays.asList("OMS 时间表", "服务器硬盘状态"), "select");
                }

                // FY-4B（对应文档表二右侧，比 FY-4A 多出 ka-AGC 和 Eb/n0(X) 项）
                {
                    int cat = 0;
                    createCategoryItems("FY-4B", "时统", cat++,
                            Arrays.asList("时统监控与B码解调时间一致?", "时统主机各指示"), "select");
                    createMixedCategoryItems("FY-4B", "天线", cat++, Arrays.asList(
                            new String[]{"天线状态", "select"},
                            new String[]{"天线方位驱动电机", "select"},
                            new String[]{"天线俯仰驱动电机", "select"},
                            new String[]{"天线方位角度", "text"},
                            new String[]{"天线俯仰角度", "text"},
                            new String[]{"天线塔基温度", "text"},
                            new String[]{"天线塔基湿度", "text"},
                            new String[]{"误差示波器", "select"},
                            new String[]{"天线 ka-AGC-A", "text"},
                            new String[]{"天线 ka-AGC-B", "text"},
                            new String[]{"天线 X-AGC-A", "text"},
                            new String[]{"天线 X-AGC-B", "text"},
                            new String[]{"天线 S-AGC-A", "text"},
                            new String[]{"天线 S-AGC-B", "text"}));
                    createMixedCategoryItems("FY-4B", "信道", cat++, Arrays.asList(
                            new String[]{"遥测待发指令数", "text"},
                            new String[]{"信道监控", "select"},
                            new String[]{"输出功率", "text"},
                            new String[]{"反射功率", "text"},
                            new String[]{"解调器 Eb/n0(Ka)", "text"},
                            new String[]{"解调器 Eb/n0(X)", "text"}));
                    createCategoryItems("FY-4B", "测控", cat++,
                            Arrays.asList("测控(是否报警)"), "ab");
                    createCategoryItems("FY-4B", "测距", cat++,
                            Arrays.asList("设备状态", "时间表", "任务执行情况"), "select");
                    createCategoryItems("FY-4B", "定轨", cat++,
                            Arrays.asList("残差", "告警信息", "在线状态"), "select");
                    createCategoryItems("FY-4B", "OMS", cat++,
                            Arrays.asList("OMS 时间表", "服务器硬盘状态"), "select");
                }

                log.info("巡检项模板数据初始化成功（已按照维护岗机房巡检记录表-V5初始化）");
            }
        };
    }

    private void createCategoryItems(String satellite, String category, int categoryOrder,
                                     List<String> itemNames, String defaultInputType) {
        int itemOrder = 0;
        for (String name : itemNames) {
            InspectionItem item = new InspectionItem();
            item.setSatellite(satellite);
            item.setCategory(category);
            item.setName(name);
            item.setSortOrder(itemOrder++);
            item.setCategorySortOrder(categoryOrder);
            item.setInputType(defaultInputType);
            itemMapper.insert(item);
        }
    }

    private void createMixedCategoryItems(String satellite, String category, int categoryOrder,
                                          List<String[]> items) {
        int itemOrder = 0;
        for (String[] itemSpec : items) {
            InspectionItem item = new InspectionItem();
            item.setSatellite(satellite);
            item.setCategory(category);
            item.setName(itemSpec[0]);
            item.setSortOrder(itemOrder++);
            item.setCategorySortOrder(categoryOrder);
            item.setInputType(itemSpec[1]);
            itemMapper.insert(item);
        }
    }
}
