package com.roncoo.education.system.dao.impl;

import com.roncoo.education.common.tools.IdWorker;
import com.roncoo.education.system.dao.SysDeptDao;
import com.roncoo.education.system.dao.impl.mapper.SysDeptMapper;
import com.roncoo.education.system.dao.impl.mapper.entity.SysDept;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class SysDeptDaoImpl implements SysDeptDao {
    @NotNull
    private final SysDeptMapper sysDeptMapper;

    @Override
    public int save(SysDept record) {
        LocalDateTime now = LocalDateTime.now();
        if (record.getId() == null) {
            record.setId(IdWorker.getId());
        }
        if (record.getCreatedAt() == null) {
            record.setCreatedAt(now);
        }
        record.setUpdatedAt(now);
        if (record.getDeleted() == null) {
            record.setDeleted(0);
        }
        return this.sysDeptMapper.insert(record);
    }

    @Override
    public int updateById(SysDept record) {
        record.setUpdatedAt(LocalDateTime.now());
        return this.sysDeptMapper.updateByPrimaryKeySelective(record);
    }

    @Override
    public SysDept getById(Long id) {
        return this.sysDeptMapper.selectByPrimaryKey(id);
    }

    @Override
    public List<SysDept> listAll() {
        return this.sysDeptMapper.selectAll();
    }

    @Override
    public int countByDeptCode(String deptCode, Long excludeId) {
        return this.sysDeptMapper.countByDeptCode(deptCode, excludeId);
    }

    @Override
    public int countByParentId(Long parentId) {
        return this.sysDeptMapper.countByParentId(parentId);
    }
}
