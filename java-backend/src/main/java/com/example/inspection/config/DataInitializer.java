package com.example.inspection.config;

import com.example.inspection.model.InspectionItem;
import com.example.inspection.model.User;
import com.example.inspection.mapper.InspectionItemMapper;
import com.example.inspection.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Arrays;
import java.util.List;

@Configuration
public class DataInitializer {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private InspectionItemMapper itemMapper;

    @Bean
    public CommandLineRunner initData() {
        return args -> {
            // 初始化管理员用户
            if (userMapper.findByUsername("admin").isEmpty()) {
                User admin = new User();
                admin.setUsername("admin");
                admin.setPassword("admin123");
                admin.setRole("admin");
                admin.setStatus("active");
                userMapper.insert(admin);
            }

            // 如果为空，则初始化巡检项模板数据
            if (itemMapper.count() == 0) {
                List<String> satellites = Arrays.asList("亚太6D", "中星16", "中星19", "中星26");
                
                for (String sat : satellites) {
                    int sortOrder = 0;
                    
                    // 基带
                    List<String> basebandItems = Arrays.asList("信关站状态", "网管状态", "服务器状态", "交换机状态", "路由器状态");
                    for (String name : basebandItems) {
                        InspectionItem item = new InspectionItem();
                        item.setSatellite(sat);
                        item.setCategory("基带");
                        item.setName(name);
                        item.setSortOrder(sortOrder++);
                        itemMapper.insert(item);
                    }
                    
                    // 射频
                    List<String> rfItems = Arrays.asList("天线 X-AGC / S-AGC / ka-AGC", "遥测待发指令数", "解调器 Eb/n0", "定轨作业界面", "OMS 时间表");
                    for (String name : rfItems) {
                        InspectionItem item = new InspectionItem();
                        item.setSatellite(sat);
                        item.setCategory("射频");
                        item.setName(name);
                        item.setSortOrder(sortOrder++);
                        itemMapper.insert(item);
                    }
                }
            }
        };
    }
}
