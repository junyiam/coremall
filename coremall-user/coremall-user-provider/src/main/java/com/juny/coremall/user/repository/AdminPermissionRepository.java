package com.juny.coremall.user.repository;


import java.util.List;

/**
 *
 * Created by jun.Y on 2026/12/16
 */
public interface AdminPermissionRepository {

    List<String> listPermissionCodes(Long adminId);
}
