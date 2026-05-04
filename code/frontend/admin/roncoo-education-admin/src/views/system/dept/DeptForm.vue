<template>
  <el-dialog :append-to-body="true" :model-value="visible" :title="formModel.id ? '编辑部门' : '新增部门'" width="640px" center align-center :destroy-on-close="true" @close="onClose">
    <el-form ref="formRef" :model="formModel" :rules="rules" label-width="96px" @submit.prevent>
      <el-form-item label="上级部门" prop="parentId">
        <el-tree-select
          v-model="formModel.parentId"
          :data="parentOptions"
          :props="{ label: 'deptName', value: 'id', children: 'children' }"
          check-strictly
          clearable
          filterable
          placeholder="根部门"
          style="width: 100%"
        />
      </el-form-item>
      <el-form-item label="部门编码" prop="deptCode">
        <el-input v-model="formModel.deptCode" maxlength="64" show-word-limit />
      </el-form-item>
      <el-form-item label="部门名称" prop="deptName">
        <el-input v-model="formModel.deptName" maxlength="100" show-word-limit />
      </el-form-item>
      <el-form-item label="负责人ID" prop="leaderUserId">
        <el-input-number v-model="formModel.leaderUserId" :min="1" controls-position="right" style="width: 100%" />
      </el-form-item>
      <el-form-item label="排序号" prop="sortNo">
        <el-input-number v-model="formModel.sortNo" :min="0" controls-position="right" style="width: 100%" />
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-radio-group v-model="formModel.status">
          <el-radio-button label="ACTIVE">启用</el-radio-button>
          <el-radio-button label="DISABLED">停用</el-radio-button>
        </el-radio-group>
      </el-form-item>
      <el-form-item label="备注" prop="remark">
        <el-input v-model="formModel.remark" type="textarea" maxlength="500" show-word-limit />
      </el-form-item>
    </el-form>
    <template #footer>
      <div class="dialog-footer">
        <el-button @click="onClose()">取消</el-button>
        <el-button type="primary" :loading="loading" @click="onSubmit()">确定</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
  import { reactive, ref } from 'vue'
  import { ElMessage } from 'element-plus'
  import { systemApi } from '@/api/system'

  const emit = defineEmits(['refresh'])

  const visible = ref(false)
  const loading = ref(false)
  const parentOptions = ref([])
  const formRef = ref()
  const formDefault = {
    id: undefined,
    parentId: undefined,
    deptCode: '',
    deptName: '',
    leaderUserId: undefined,
    sortNo: 0,
    status: 'ACTIVE',
    remark: ''
  }
  const formModel = reactive({ ...formDefault })
  const rules = {
    deptCode: [{ required: true, message: '请输入部门编码', trigger: 'blur' }],
    deptName: [{ required: true, message: '请输入部门名称', trigger: 'blur' }],
    status: [{ required: true, message: '请选择状态', trigger: 'change' }]
  }

  const onOpen = (item, parentId, tree = []) => {
    parentOptions.value = tree
    Object.assign(formModel, formDefault)
    if (item) {
      Object.assign(formModel, item)
    }
    if (parentId !== undefined && parentId !== null) {
      formModel.parentId = parentId
    }
    if (!formModel.parentId) {
      formModel.parentId = undefined
    }
    visible.value = true
  }

  const onSubmit = async () => {
    const valid = await formRef.value.validate()
    if (!valid || loading.value) return
    loading.value = true
    try {
      const payload = {
        ...formModel,
        parentId: formModel.parentId || 0
      }
      if (payload.id) {
        await systemApi.sysDeptEdit(payload)
        ElMessage.success('编辑成功')
      } else {
        await systemApi.sysDeptSave(payload)
        ElMessage.success('新增成功')
      }
      emit('refresh')
      onClose()
    } finally {
      loading.value = false
    }
  }

  const onClose = () => {
    visible.value = false
    Object.assign(formModel, formDefault)
    formRef.value?.clearValidate()
  }

  defineExpose({ onOpen })
</script>
