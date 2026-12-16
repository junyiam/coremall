package com.juny.coremall.auth.repository;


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

    private final AdminLoginLogRepository logRepository;

    @Override
    public void save(AdminLoginLogPO log) {
        logRepository.save(log);
    }
}
