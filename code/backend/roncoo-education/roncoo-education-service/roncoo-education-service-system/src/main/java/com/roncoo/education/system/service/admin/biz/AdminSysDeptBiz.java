package com.roncoo.education.system.service.admin.biz;

import cn.hutool.core.util.ObjectUtil;
import com.roncoo.education.common.base.SortReq;
import com.roncoo.education.common.base.ThreadContext;
import com.roncoo.education.common.core.base.Result;
import com.roncoo.education.common.core.enums.ResultEnum;
import com.roncoo.education.common.tools.BeanUtil;
import com.roncoo.education.system.dao.SysDeptDao;
import com.roncoo.education.system.dao.impl.mapper.entity.SysDept;
import com.roncoo.education.system.service.admin.req.AdminSysDeptSaveReq;
import com.roncoo.education.system.service.admin.req.AdminSysDeptStatusReq;
import com.roncoo.education.system.service.admin.req.AdminSysDeptUpdateReq;
import com.roncoo.education.system.service.admin.req.AdminSysDeptViewReq;
import com.roncoo.education.system.service.admin.resp.AdminSysDeptResp;
import com.roncoo.education.system.service.biz.DataScope;
import com.roncoo.education.system.service.biz.DataScopeBiz;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class AdminSysDeptBiz {
    private static final long ROOT_PARENT_ID = 0L;
    private static final String ROOT_ANCESTORS = "0";
    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final String STATUS_DISABLED = "DISABLED";

    @NotNull
    private final SysDeptDao dao;

    @NotNull
    private final DataScopeBiz dataScopeBiz;

    public Result<List<AdminSysDeptResp>> tree() {
        List<SysDept> deptList = filterByDataScope(dao.listAll());
        List<AdminSysDeptResp> nodes = deptList.stream()
                .map(item -> BeanUtil.copyProperties(item, AdminSysDeptResp.class))
                .collect(Collectors.toList());
        Map<Long, AdminSysDeptResp> nodeMap = nodes.stream()
                .collect(Collectors.toMap(AdminSysDeptResp::getId, item -> item, (left, right) -> left));
        List<AdminSysDeptResp> roots = new ArrayList<>();
        for (AdminSysDeptResp node : nodes) {
            if (node.getParentId() == null || node.getParentId() == ROOT_PARENT_ID || !nodeMap.containsKey(node.getParentId())) {
                roots.add(node);
                continue;
            }
            nodeMap.get(node.getParentId()).getChildren().add(node);
        }
        return Result.success(roots);
    }

    public Result<String> save(AdminSysDeptSaveReq req) {
        Result<String> validateResult = validateBase(req.getDeptCode(), req.getDeptName(), req.getStatus());
        if (!ResultEnum.SUCCESS.getCode().equals(validateResult.getCode())) {
            return validateResult;
        }
        Long parentId = req.getParentId() == null ? ROOT_PARENT_ID : req.getParentId();
        SysDept parent = getParent(parentId);
        if (parentId != ROOT_PARENT_ID && parent == null) {
            return Result.error("父部门不存在");
        }
        if (dao.countByDeptCode(req.getDeptCode(), null) > 0) {
            return Result.error("部门编码已存在");
        }
        SysDept record = new SysDept()
                .setParentId(parentId)
                .setAncestors(buildAncestors(parent))
                .setDeptCode(req.getDeptCode())
                .setDeptName(req.getDeptName())
                .setDeptFullName(buildFullName(parent, req.getDeptName()))
                .setLeaderUserId(req.getLeaderUserId())
                .setSortNo(req.getSortNo() == null ? 0 : req.getSortNo())
                .setStatus(StringUtils.hasText(req.getStatus()) ? req.getStatus() : STATUS_ACTIVE)
                .setRemark(req.getRemark());
        int results = dao.save(record);
        if (results > 0) {
            return Result.success("操作成功");
        }
        return Result.error(ResultEnum.SYSTEM_SAVE_FAIL);
    }

    public Result<String> update(AdminSysDeptUpdateReq req) {
        if (req.getId() == null) {
            return Result.error("部门ID不能为空");
        }
        Result<String> validateResult = validateBase(req.getDeptCode(), req.getDeptName(), req.getStatus());
        if (!ResultEnum.SUCCESS.getCode().equals(validateResult.getCode())) {
            return validateResult;
        }
        SysDept oldRecord = dao.getById(req.getId());
        if (oldRecord == null) {
            return Result.error("部门不存在");
        }
        Long parentId = req.getParentId() == null ? ROOT_PARENT_ID : req.getParentId();
        if (Objects.equals(parentId, req.getId())) {
            return Result.error("上级部门不能选择自己");
        }
        SysDept parent = getParent(parentId);
        if (parentId != ROOT_PARENT_ID && parent == null) {
            return Result.error("父部门不存在");
        }
        if (parent != null && containsAncestor(parent.getAncestors(), req.getId())) {
            return Result.error("上级部门不能选择自己的下级部门");
        }
        if (!Objects.equals(oldRecord.getParentId(), parentId) && dao.countByParentId(req.getId()) > 0) {
            return Result.error("当前部门存在下级部门，暂不支持直接移动");
        }
        if (dao.countByDeptCode(req.getDeptCode(), req.getId()) > 0) {
            return Result.error("部门编码已存在");
        }
        SysDept record = new SysDept()
                .setId(req.getId())
                .setParentId(parentId)
                .setAncestors(buildAncestors(parent))
                .setDeptCode(req.getDeptCode())
                .setDeptName(req.getDeptName())
                .setDeptFullName(buildFullName(parent, req.getDeptName()))
                .setLeaderUserId(req.getLeaderUserId())
                .setSortNo(req.getSortNo() == null ? 0 : req.getSortNo())
                .setStatus(StringUtils.hasText(req.getStatus()) ? req.getStatus() : oldRecord.getStatus())
                .setRemark(req.getRemark());
        int results = dao.updateById(record);
        if (results > 0) {
            return Result.success("操作成功");
        }
        return Result.error(ResultEnum.SYSTEM_UPDATE_FAIL);
    }

    public Result<String> updateStatus(AdminSysDeptStatusReq req) {
        if (req.getId() == null) {
            return Result.error("部门ID不能为空");
        }
        if (!isValidStatus(req.getStatus())) {
            return Result.error("部门状态不合法");
        }
        SysDept record = dao.getById(req.getId());
        if (ObjectUtil.isNull(record)) {
            return Result.error("部门不存在");
        }
        if (STATUS_DISABLED.equals(req.getStatus()) && dao.countByParentId(req.getId()) > 0) {
            return Result.error("当前部门存在下级部门，不能直接停用");
        }
        int results = dao.updateById(new SysDept().setId(req.getId()).setStatus(req.getStatus()));
        if (results > 0) {
            return Result.success("操作成功");
        }
        return Result.error(ResultEnum.SYSTEM_UPDATE_FAIL);
    }

    public Result<AdminSysDeptResp> view(AdminSysDeptViewReq req) {
        if (req.getId() == null) {
            return Result.error("部门ID不能为空");
        }
        SysDept record = dao.getById(req.getId());
        if (ObjectUtil.isNull(record)) {
            return Result.error("部门不存在");
        }
        return Result.success(BeanUtil.copyProperties(record, AdminSysDeptResp.class));
    }

    public Result<Integer> sort(List<SortReq> req) {
        if (req == null || req.isEmpty()) {
            return Result.success(0);
        }
        int count = 0;
        for (SortReq item : req) {
            if (item.getId() == null || item.getSort() == null) {
                continue;
            }
            count += dao.updateById(new SysDept().setId(item.getId()).setSortNo(item.getSort()));
        }
        return Result.success(count);
    }

    private Result<String> validateBase(String deptCode, String deptName, String status) {
        if (!StringUtils.hasText(deptCode)) {
            return Result.error("部门编码不能为空");
        }
        if (!StringUtils.hasText(deptName)) {
            return Result.error("部门名称不能为空");
        }
        if (StringUtils.hasText(status) && !isValidStatus(status)) {
            return Result.error("部门状态不合法");
        }
        return Result.success("ok");
    }

    private boolean isValidStatus(String status) {
        return STATUS_ACTIVE.equals(status) || STATUS_DISABLED.equals(status);
    }

    private SysDept getParent(Long parentId) {
        if (parentId == null || parentId == ROOT_PARENT_ID) {
            return null;
        }
        return dao.getById(parentId);
    }

    private String buildAncestors(SysDept parent) {
        if (parent == null) {
            return ROOT_ANCESTORS;
        }
        return parent.getAncestors() + "," + parent.getId();
    }

    private String buildFullName(SysDept parent, String deptName) {
        if (parent == null || !StringUtils.hasText(parent.getDeptFullName())) {
            return deptName;
        }
        return parent.getDeptFullName() + "/" + deptName;
    }

    private boolean containsAncestor(String ancestors, Long id) {
        if (!StringUtils.hasText(ancestors) || id == null) {
            return false;
        }
        String target = String.valueOf(id);
        for (String item : ancestors.split(",")) {
            if (target.equals(item)) {
                return true;
            }
        }
        return false;
    }

    private List<SysDept> filterByDataScope(List<SysDept> deptList) {
        if (deptList == null || deptList.isEmpty()) {
            return deptList;
        }
        DataScope scope = dataScopeBiz.calculate(ThreadContext.userId());
        if (scope.isAll()) {
            return deptList;
        }
        List<Long> visibleIds = dataScopeBiz.expandVisibleDeptIds(scope);
        if (visibleIds.isEmpty() && scope.isSelf()) {
            Long currentDeptId = dataScopeBiz.getCurrentDeptId(ThreadContext.userId());
            visibleIds = currentDeptId == null ? Collections.emptyList() : Collections.singletonList(currentDeptId);
        }
        if (visibleIds.isEmpty()) {
            return Collections.emptyList();
        }
        Set<Long> visibleIdSet = new HashSet<>(visibleIds);
        return deptList.stream()
                .filter(item -> item != null && item.getId() != null && visibleIdSet.contains(item.getId()))
                .collect(Collectors.toList());
    }
}
