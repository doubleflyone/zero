package com.example.inspection.config;

import com.example.inspection.mapper.InspectionItemMapper;
import com.example.inspection.mapper.UserMapper;
import com.example.inspection.model.User;
import com.example.inspection.util.PasswordEncoderUtil;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DataInitializerTest {

    @Test
    void doesNotDeleteExistingUsersWhenInitializingEmptyInspectionItems() throws Exception {
        UserMapper userMapper = mock(UserMapper.class);
        InspectionItemMapper itemMapper = mock(InspectionItemMapper.class);
        PasswordEncoderUtil encoder = new PasswordEncoderUtil();

        User admin = new User();
        admin.setId(1L);
        admin.setUsername("admin");
        admin.setPassword(encoder.encode("strong-pass"));
        admin.setRole("admin");
        admin.setStatus("active");

        when(userMapper.findByUsername("admin")).thenReturn(Optional.of(admin));
        when(itemMapper.count()).thenReturn(0L);

        DataInitializer initializer = new DataInitializer(userMapper, itemMapper, encoder, "admin123");
        initializer.initData().run();

        verify(userMapper, never()).deleteById(any());
        verify(userMapper, never()).findAll();
        verify(itemMapper, atLeastOnce()).insert(any());
    }
}
