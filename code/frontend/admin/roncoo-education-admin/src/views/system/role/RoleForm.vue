<template>
  <el-dialog :append-to-body="true" :model-value="visible" :title="formModel.id ? '修改' : '添加'" width="600px" center align-center :destroy-on-close="true" @close="onClose">
    <el-form ref="formRef" :model="formModel" :rules="rules" label-width="80px">
      <el-form-item label="角色名称" prop="roleName">
        <el-input v-model="formModel.roleName" class="form-group" maxlength="50" show-word-limit />
      </el-form-item>
      <el-form-item label="角色编码" prop="roleCode">
        <el-input v-model="formModel.roleCode" class="form-group" :disabled="formModel.isSystem" maxlength="64" show-word-limit placeholder="例如 TRAINING_ADMIN" />
      </el-form-item>
      <el-form-item label="角色类型" prop="roleType">
        <el-select v-model="formModel.roleType" class="form-group">
          <el-option label="系统管理员" value="SYSTEM_ADMIN" />
          <el-option label="培训管理员" value="TRAINING_ADMIN" />
          <el-option label="讲师" value="LECTURER" />
          <el-option label="学员" value="LEARNER" />
          <el-option label="审计员" value="AUDITOR" />
          <el-option label="监考员" value="PROCTOR" />
          <el-option label="自定义" value="CUSTOM" />
        </el-select>
      </el-form-item>
      <el-form-item label="数据范围" prop="dataScope">
        <el-select v-model="formModel.dataScope" class="form-group">
          <el-option label="全部数据" value="ALL" />
          <el-option label="本部门" value="DEPT" />
          <el-option label="本部门及下级" value="DEPT_AND_CHILD" />
          <el-option label="仅本人" value="SELF" />
          <el-option label="自定义部门" value="CUSTOM" />
        </el-select>
      </el-form-item>
      <el-form-item label="包含下级" prop="includeChildren">
        <el-switch v-model="formModel.includeChildren" inline-prompt active-text="是" inactive-text="否" />
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="formModel.status" class="form-group">
          <el-option label="启用" value="ACTIVE" />
          <el-option label="禁用" value="DISABLED" />
        </el-select>
      </el-form-item>
      <el-form-item label="排序" prop="sort">
        <el-input-number v-model="formModel.sort" :min="0" controls-position="right" />
      </el-form-item>
      <el-form-item label="备注" prop="remark">
        <el-input v-model="formModel.remark" class="form-group" maxlength="500" show-word-limit type="textarea" />
      </el-form-item>
    </el-form>
    <template #footer>
      <div class="dialog-footer">
        <el-button @click="onClose()">取 消</el-button>
        <el-button type="primary" @click="onSubmit()">确 定</el-button>
      </div>
    </template>
  </el-dialog>
</template>
<script setup>
  import { systemApi } from '@/api/system'
  import { reactive, ref } from 'vue'
  import { ElMessage } from 'element-plus'

  // 校验规则
  const formRef = ref()
  const rules = {
    roleName: [{ required: true, message: '不能为空', trigger: 'blur' }],
    roleCode: [{ required: true, message: '不能为空', trigger: 'blur' }],
    roleType: [{ required: true, message: '不能为空', trigger: 'change' }],
    dataScope: [{ required: true, message: '不能为空', trigger: 'change' }],
    status: [{ required: true, message: '不能为空', trigger: 'change' }]
  }

  // 表单
  const loading = ref(false) // 加载进度状态
  const emit = defineEmits(['refresh'])
  const formDefault = {
    id: undefined,
    roleName: undefined,
    roleCode: undefined,
    roleType: 'CUSTOM',
    dataScope: 'ALL',
    includeChildren: true,
    status: 'ACTIVE',
    statusId: 1,
    isSystem: false,
    remark: undefined,
    sort: 1
  }
  const formModel = reactive({ ...formDefault })
  const onSubmit = async () => {
    // 校验
    const valid = await formRef.value.validate()
    if (!valid) return

    if (loading.value === true) {
      ElMessage.warning('正在处理···')
      return
    }
    loading.value = true
    try {
      if (formModel.id) {
        await systemApi.sysRoleEdit(formModel)
        ElMessage.success('修改成功')
      } else {
        await systemApi.sysRoleSave(formModel)
        ElMessage.success('添加成功')
      }
      emit('refresh')
      onClose()
    } finally {
      loading.value = false
    }
  }

  // 打开和关闭
  const visible = ref(false) // 弹窗显示状态
  const onOpen = (item) => {
    if (item) {
      Object.assign(formModel, item)
    }
    visible.value = true
  }
  defineExpose({ onOpen })
  const onClose = () => {
    visible.value = false
    Object.assign(formModel, formDefault)
  }
</script>
