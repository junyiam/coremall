package com.juny.coremall.auth.repository;


import com.juny.coremall.auth.persistence.po.AdminLoginLogPO;

/**
 *
 * Created by jun.Y on 2026/12/13
 */
public interface AdminUserRepository {
    void saveLoginLog(AdminLoginLogPO log);
}
