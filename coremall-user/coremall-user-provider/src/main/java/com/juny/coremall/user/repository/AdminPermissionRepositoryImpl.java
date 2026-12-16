package com.juny.coremall.user.repository;


import com.juny.coremall.user.mapper.AdminPermissionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 *
 * Created by jun.Y on 2026/12/16
 */
@Repository
@RequiredArgsConstructor
public class AdminPermissionRepositoryImpl implements AdminPermissionRepository {

    private final AdminPermissionMapper adminPermissionMapper;

    @Override
    public List<String> listPermissionCodes(Long adminId) {
        return adminPermissionMapper.selectPermissionCodesByAdminId(adminId);
    }
}
