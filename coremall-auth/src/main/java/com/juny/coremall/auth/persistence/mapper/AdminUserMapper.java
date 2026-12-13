package com.juny.coremall.auth.persistence.mapper;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.juny.coremall.auth.persistence.po.AdminUserPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 *
 * Created by jun.Y on 2026/12/13
 */
@Mapper
public interface AdminUserMapper extends BaseMapper<AdminUserPO> {

    /**
     * 登录查询：只取登录校验需要的列
     * 走 uk_username (username, deleted) 索引。
     */
    @Select("""
            SELECT id, username, password, real_name, status,
                   failed_count, locked_until, version
            FROM t_admin_user
            WHERE username = #{username} AND deleted =0
            LIMIT 1
            """)
    AdminUserPO selectForLogin(@Param("username") String username);
}
