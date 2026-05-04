package com.roncoo.education.system.dao.impl.mapper;

import com.roncoo.education.system.dao.impl.mapper.entity.SysUser;
import com.roncoo.education.system.dao.impl.mapper.entity.SysUserExample;
import com.roncoo.education.system.service.admin.req.AdminSysUserPageReq;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SysUserMapper {
    int countByExample(SysUserExample example);

    int deleteByExample(SysUserExample example);

    int deleteByPrimaryKey(Long id);

    int insert(SysUser record);

    int insertSelective(SysUser record);

    List<SysUser> selectByExample(SysUserExample example);

    int countEnterprisePage(@Param("req") AdminSysUserPageReq req);

    List<SysUser> selectEnterprisePage(@Param("req") AdminSysUserPageReq req, @Param("limitStart") int limitStart, @Param("pageSize") int pageSize);

    List<SysUser> selectEnterpriseList(@Param("req") AdminSysUserPageReq req);

    SysUser selectByPrimaryKey(Long id);

    int countByMobile(@Param("mobile") String mobile, @Param("excludeId") Long excludeId);

    int countByUsername(@Param("username") String username, @Param("excludeId") Long excludeId);

    int countByEmployeeNo(@Param("employeeNo") String employeeNo, @Param("excludeId") Long excludeId);

    int countByEmail(@Param("email") String email, @Param("excludeId") Long excludeId);

    int updateByExampleSelective(@Param("record") SysUser record, @Param("example") SysUserExample example);

    int updateByExample(@Param("record") SysUser record, @Param("example") SysUserExample example);

    int updateByPrimaryKeySelective(SysUser record);

    int updateByPrimaryKey(SysUser record);
}
