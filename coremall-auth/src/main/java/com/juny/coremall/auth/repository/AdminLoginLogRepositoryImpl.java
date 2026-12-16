package com.juny.coremall.auth.repository;


import com.juny.coremall.auth.persistence.mapper.AdminLoginLogMapper;
import com.juny.coremall.auth.persistence.mapper.AdminPermissionMapper;
import com.juny.coremall.auth.persistence.po.AdminLoginLogPO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 *
 * Created by jun.Y on 2026/12/16
 */
@Repository
@RequiredArgsConstructor
public class AdminLoginLogRepositoryImpl implements AdminLoginLogRepository {

    private final AdminLoginLogMapper adminPermissionMapper;

    @Override
    public void save(AdminLoginLogPO log) {
        adminPermissionMapper.insert(log);
    }
}
