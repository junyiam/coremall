package com.juny.coremall.auth.repository;


import com.juny.coremall.auth.persistence.po.AdminLoginLogPO;
import com.juny.coremall.auth.persistence.po.AdminUserPO;

import java.util.List;
import java.util.Optional;

/**
 *
 * Created by jun.Y on 2026/12/13
 */
public interface AdminUserRepository {

    Optional<AdminUserPO> findByUsername(String username);

    List<String> findPermissions(Long adminId);

    void updateLoginState(AdminUserPO user);

    void updateLastLogin(Long adminId, String clientIp);

    void saveLoginLog(AdminLoginLogPO log);
}
