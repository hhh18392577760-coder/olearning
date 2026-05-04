package com.roncoo.education.system.dao.impl.mapper;

import com.roncoo.education.system.dao.impl.mapper.entity.SysDept;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SysDeptMapper {
    int insert(SysDept record);

    int updateByPrimaryKeySelective(SysDept record);

    SysDept selectByPrimaryKey(Long id);

    List<SysDept> selectAll();

    int countByDeptCode(@Param("deptCode") String deptCode, @Param("excludeId") Long excludeId);

    int countByParentId(Long parentId);
}
