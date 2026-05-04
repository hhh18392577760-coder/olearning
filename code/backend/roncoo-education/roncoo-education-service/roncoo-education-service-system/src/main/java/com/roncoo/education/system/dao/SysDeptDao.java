package com.roncoo.education.system.dao;

import com.roncoo.education.system.dao.impl.mapper.entity.SysDept;

import java.util.List;

public interface SysDeptDao {
    int save(SysDept record);

    int updateById(SysDept record);

    SysDept getById(Long id);

    List<SysDept> listAll();

    int countByDeptCode(String deptCode, Long excludeId);

    int countByParentId(Long parentId);
}
