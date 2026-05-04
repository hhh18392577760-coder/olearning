package com.roncoo.education.system.dao;

import com.roncoo.education.common.base.page.Page;
import com.roncoo.education.system.dao.impl.mapper.entity.SysUser;
import com.roncoo.education.system.dao.impl.mapper.entity.SysUserExample;
import com.roncoo.education.system.service.admin.req.AdminSysUserPageReq;

import java.util.List;

public interface SysUserDao {
    int save(SysUser record);

    int deleteById(Long id);

    int updateById(SysUser record);

    int updateByExampleSelective(SysUser record, SysUserExample example);

    SysUser getById(Long id);

    Page<SysUser> page(int pageCurrent, int pageSize, SysUserExample example);

    Page<SysUser> pageEnterprise(AdminSysUserPageReq req);

    List<SysUser> listEnterprise(AdminSysUserPageReq req);

    SysUser getByMobile(String mobile);

    int countByMobile(String mobile, Long excludeId);

    int countByUsername(String username, Long excludeId);

    int countByEmployeeNo(String employeeNo, Long excludeId);

    int countByEmail(String email, Long excludeId);

    List<SysUser> listByIds(List<Long> userIds);
}
