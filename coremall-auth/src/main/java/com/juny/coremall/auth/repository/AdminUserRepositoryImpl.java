package com.juny.coremall.auth.repository;


import com.juny.coremall.auth.persistence.mapper.AdminLoginLogMapper;
import com.juny.coremall.auth.persistence.mapper.AdminUserMapper;
import com.juny.coremall.auth.persistence.mapper.AdminPermissionMapper;
import com.juny.coremall.auth.persistence.po.AdminLoginLogPO;
import com.juny.coremall.auth.persistence.po.AdminUserPO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 *
 * Created by jun.Y on 2026/12/13
 */
@Repository
@RequiredArgsConstructor
public class AdminUserRepositoryImpl implements AdminUserRepository {

    private final AdminUserMapper adminUserMapper;
    private final AdminPermissionMapper permissionMapper;
    private final AdminLoginLogMapper loginLogMapper;

    @Override
    public Optional<AdminUserPO> findByUsername(String username) {
        return Optional.ofNullable(adminUserMapper.selectForLogin(username));
    }

    @Override
    public List<String> findPermissions(Long adminId) {
        return permissionMapper.selectPermissionsByAdminId(adminId);
    }

    @Override
    public void updateLoginState(AdminUserPO user) {
        // updateById 只更新非 null 字段， @Version 自动带乐观锁条件
        adminUserMapper.updateById(user);
    }

    @Override
    public void updateLastLogin(Long adminId, String clientIp) {
        AdminUserPO update = new AdminUserPO();
        update.setId(adminId);
        update.setLastLoginAt(LocalDateTime.now());
        update.setLastLoginIp(clientIp);
        adminUserMapper.updateById(update);
    }

    @Override
    public void saveLoginLog(AdminLoginLogPO log) {
        loginLogMapper.insert(log);
    }
}
