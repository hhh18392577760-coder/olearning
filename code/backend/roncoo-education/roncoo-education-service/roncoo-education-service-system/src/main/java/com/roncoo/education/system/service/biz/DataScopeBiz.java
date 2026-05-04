package com.roncoo.education.system.service.biz;

import cn.hutool.core.collection.CollUtil;
import com.roncoo.education.system.dao.SysDeptDao;
import com.roncoo.education.system.dao.SysRoleDao;
import com.roncoo.education.system.dao.SysRoleUserDao;
import com.roncoo.education.system.dao.SysUserDao;
import com.roncoo.education.system.dao.impl.mapper.entity.SysDept;
import com.roncoo.education.system.dao.impl.mapper.entity.SysRole;
import com.roncoo.education.system.dao.impl.mapper.entity.SysRoleUser;
import com.roncoo.education.system.dao.impl.mapper.entity.SysUser;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class DataScopeBiz {
    private static final String ROLE_STATUS_ACTIVE = "ACTIVE";
    private static final String ROLE_SCOPE_ALL = "ALL";
    private static final String ROLE_SCOPE_DEPT = "DEPT";
    private static final String ROLE_SCOPE_DEPT_AND_CHILD = "DEPT_AND_CHILD";
    private static final String ROLE_SCOPE_CUSTOM_DEPT = "CUSTOM_DEPT";
    private static final String ROLE_SCOPE_SELF = "SELF";
    private static final String LEGACY_SCOPE_SELF_DEPT = "SELF_DEPT";

    @NotNull
    private final SysUserDao sysUserDao;
    @NotNull
    private final SysRoleUserDao sysRoleUserDao;
    @NotNull
    private final SysRoleDao sysRoleDao;
    @NotNull
    private final SysDeptDao sysDeptDao;

    public DataScope calculate(Long userId) {
        DataScope scope = new DataScope();
        scope.setUserId(userId);
        if (userId == null) {
            return scope;
        }

        SysUser user = sysUserDao.getById(userId);
        if (user == null) {
            return scope;
        }

        List<SysRoleUser> roleUsers = sysRoleUserDao.listByUserId(userId);
        if (CollUtil.isEmpty(roleUsers)) {
            return scope;
        }
        List<SysRole> roles = sysRoleDao.listByIds(roleUsers.stream().map(SysRoleUser::getRoleId).collect(Collectors.toList()));
        if (CollUtil.isEmpty(roles)) {
            return scope;
        }

        List<SysRole> activeRoles = roles.stream().filter(this::isActiveRole).collect(Collectors.toList());
        scope.setRoleCodes(activeRoles.stream().map(SysRole::getRoleCode).filter(StringUtils::hasText).collect(Collectors.toList()));
        if (CollUtil.isEmpty(activeRoles)) {
            return scope;
        }
        if (activeRoles.stream().anyMatch(role -> ROLE_SCOPE_ALL.equals(normalizeScope(role.getDataScope())))) {
            scope.setScopeType(DataScope.ALL);
            scope.setSource("ROLE_DEFAULT");
            return scope;
        }

        Set<Long> deptIds = new LinkedHashSet<>();
        boolean hasDeptScope = false;
        for (SysRole role : activeRoles) {
            String roleScope = normalizeScope(role.getDataScope());
            if (ROLE_SCOPE_DEPT_AND_CHILD.equals(roleScope)) {
                hasDeptScope = true;
                deptIds.addAll(expandDept(user.getDeptId(), true));
            } else if (ROLE_SCOPE_DEPT.equals(roleScope)) {
                hasDeptScope = true;
                deptIds.addAll(expandDept(user.getDeptId(), Boolean.TRUE.equals(role.getIncludeChildren())));
            } else if (ROLE_SCOPE_CUSTOM_DEPT.equals(roleScope)) {
                hasDeptScope = true;
                deptIds.addAll(expandDept(user.getDeptId(), Boolean.TRUE.equals(role.getIncludeChildren())));
            } else if (ROLE_SCOPE_SELF.equals(roleScope)) {
                // SELF does not add department IDs.
            }
        }

        if (hasDeptScope && CollUtil.isNotEmpty(deptIds)) {
            scope.setScopeType(DataScope.DEPT_SET);
            scope.setDeptIds(new ArrayList<>(deptIds));
            scope.setSource("ROLE_DEFAULT");
        }
        return scope;
    }

    public List<Long> listCurrentRoleIds(Long userId) {
        if (userId == null) {
            return new ArrayList<>();
        }
        List<SysRoleUser> roleUsers = sysRoleUserDao.listByUserId(userId);
        if (CollUtil.isEmpty(roleUsers)) {
            return new ArrayList<>();
        }
        return roleUsers.stream()
                .map(SysRoleUser::getRoleId)
                .filter(item -> item != null)
                .distinct()
                .collect(Collectors.toList());
    }

    public List<Long> expandVisibleDeptIds(DataScope scope) {
        if (scope == null || scope.isAll()) {
            return new ArrayList<>();
        }
        if (CollUtil.isEmpty(scope.getDeptIds())) {
            return new ArrayList<>();
        }
        Set<Long> visibleIds = new LinkedHashSet<>(scope.getDeptIds());
        List<SysDept> deptList = sysDeptDao.listAll();
        if (CollUtil.isEmpty(deptList)) {
            return new ArrayList<>(visibleIds);
        }
        for (SysDept dept : deptList) {
            if (dept == null || dept.getId() == null || !visibleIds.contains(dept.getId())) {
                continue;
            }
            if (!StringUtils.hasText(dept.getAncestors())) {
                continue;
            }
            for (String ancestor : dept.getAncestors().split(",")) {
                if (StringUtils.hasText(ancestor) && !"0".equals(ancestor)) {
                    visibleIds.add(Long.valueOf(ancestor));
                }
            }
        }
        return new ArrayList<>(visibleIds);
    }

    public Long getCurrentDeptId(Long userId) {
        if (userId == null) {
            return null;
        }
        SysUser user = sysUserDao.getById(userId);
        return user == null ? null : user.getDeptId();
    }

    private boolean isActiveRole(SysRole role) {
        return role != null && (ROLE_STATUS_ACTIVE.equals(role.getStatus()) || (role.getStatus() == null && role.getStatusId() != null && role.getStatusId() == 1));
    }

    private String normalizeScope(String dataScope) {
        if (!StringUtils.hasText(dataScope)) {
            return ROLE_SCOPE_SELF;
        }
        if (LEGACY_SCOPE_SELF_DEPT.equals(dataScope)) {
            return ROLE_SCOPE_DEPT;
        }
        return dataScope;
    }

    private List<Long> expandDept(Long deptId, boolean includeChildren) {
        List<Long> result = new ArrayList<>();
        if (deptId == null) {
            return result;
        }
        result.add(deptId);
        if (!includeChildren) {
            return result;
        }
        List<SysDept> deptList = sysDeptDao.listAll();
        if (CollUtil.isEmpty(deptList)) {
            return result;
        }
        String needle = "," + deptId + ",";
        for (SysDept dept : deptList) {
            if (dept == null || dept.getId() == null || dept.getAncestors() == null) {
                continue;
            }
            String ancestors = "," + dept.getAncestors() + ",";
            if (ancestors.contains(needle) && isActiveDept(dept)) {
                result.add(dept.getId());
            }
        }
        return result;
    }

    private boolean isActiveDept(SysDept dept) {
        return "ACTIVE".equals(dept.getStatus()) && (dept.getDeleted() == null || dept.getDeleted() == 0);
    }
}
