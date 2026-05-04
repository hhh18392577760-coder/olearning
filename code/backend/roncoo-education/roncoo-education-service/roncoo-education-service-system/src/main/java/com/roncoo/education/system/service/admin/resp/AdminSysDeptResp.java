package com.roncoo.education.system.service.admin.resp;

import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@Accessors(chain = true)
public class AdminSysDeptResp implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long parentId;
    private String ancestors;
    private String deptCode;
    private String deptName;
    private String deptFullName;
    private Long leaderUserId;
    private Integer sortNo;
    private String status;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<AdminSysDeptResp> children = new ArrayList<>();
}
