package com.roncoo.education.system.service.biz;

import java.util.ArrayList;
import java.util.List;

public class DataScope {
    public static final String ALL = "ALL";
    public static final String DEPT_SET = "DEPT_SET";
    public static final String SELF = "SELF";

    private String scopeType = SELF;
    private List<Long> deptIds = new ArrayList<>();
    private Long userId;
    private List<String> roleCodes = new ArrayList<>();
    private String source = "FALLBACK_SELF";

    public boolean isAll() {
        return ALL.equals(scopeType);
    }

    public boolean isDeptSet() {
        return DEPT_SET.equals(scopeType);
    }

    public boolean isSelf() {
        return SELF.equals(scopeType);
    }

    public String getScopeType() {
        return scopeType;
    }

    public void setScopeType(String scopeType) {
        this.scopeType = scopeType;
    }

    public List<Long> getDeptIds() {
        return deptIds;
    }

    public void setDeptIds(List<Long> deptIds) {
        this.deptIds = deptIds == null ? new ArrayList<>() : deptIds;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public List<String> getRoleCodes() {
        return roleCodes;
    }

    public void setRoleCodes(List<String> roleCodes) {
        this.roleCodes = roleCodes == null ? new ArrayList<>() : roleCodes;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }
}
