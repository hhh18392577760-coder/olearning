<template>
  <el-dialog :append-to-body="true" :model-value="visible" :title="formModel.id ? '编辑用户' : '新增用户'" width="760px" center align-center :destroy-on-close="true" @close="onClose">
    <el-form ref="formRef" :model="formModel" :rules="rules" label-width="96px" @submit.prevent>
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="手机号" prop="mobile">
            <el-input v-model="formModel.mobile" maxlength="32" show-word-limit />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="姓名" prop="realName">
            <el-input v-model="formModel.realName" maxlength="64" show-word-limit />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="用户名" prop="username">
            <el-input v-model="formModel.username" maxlength="64" show-word-limit placeholder="为空时默认手机号" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="员工号" prop="employeeNo">
            <el-input v-model="formModel.employeeNo" maxlength="64" show-word-limit placeholder="为空时默认手机号" />
          </el-form-item>
        </el-col>
        <el-col v-if="!formModel.id" :span="12">
          <el-form-item label="初始密码" prop="mobilePwd">
            <el-input v-model="formModel.mobilePwd" show-password />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="邮箱" prop="email">
            <el-input v-model="formModel.email" maxlength="128" show-word-limit />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="部门" prop="deptId">
            <el-tree-select
              v-model="formModel.deptId"
              :data="deptOptions"
              :props="{ label: 'deptName', value: 'id', children: 'children' }"
              check-strictly
              clearable
              filterable
              placeholder="请选择部门"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="岗位ID" prop="postId">
            <el-input-number v-model="formModel.postId" :min="1" controls-position="right" style="width: 100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="职级ID" prop="gradeId">
            <el-input-number v-model="formModel.gradeId" :min="1" controls-position="right" style="width: 100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="用户类型" prop="userType">
            <el-select v-model="formModel.userType" style="width: 100%">
              <el-option label="员工" value="EMPLOYEE" />
              <el-option label="讲师" value="LECTURER" />
              <el-option label="管理员" value="ADMIN" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="状态" prop="status">
            <el-select v-model="formModel.status" style="width: 100%">
              <el-option label="启用" value="ACTIVE" />
              <el-option label="停用" value="DISABLED" />
              <el-option label="锁定" value="LOCKED" />
              <el-option label="离职" value="RESIGNED" />
              <el-option label="待激活" value="PENDING" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="24">
          <el-form-item label="备注" prop="remark">
            <el-input v-model="formModel.remark" maxlength="500" show-word-limit type="textarea" />
          </el-form-item>
        </el-col>
      </el-row>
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
  import { encrypt } from '@/utils/base.js'

  const emit = defineEmits(['refresh'])
  const visible = ref(false)
  const loading = ref(false)
  const formRef = ref()
  const deptOptions = ref([])

  const formDefault = {
    id: undefined,
    mobile: '',
    mobilePwd: '',
    username: '',
    employeeNo: '',
    realName: '',
    email: '',
    deptId: undefined,
    postId: undefined,
    gradeId: undefined,
    userType: 'EMPLOYEE',
    status: 'ACTIVE',
    remark: '',
    sort: 1
  }
  const formModel = reactive({ ...formDefault })

  const rules = {
    mobile: [{ required: true, message: '请输入手机号', trigger: 'blur' }],
    mobilePwd: [
      {
        validator: (_rule, value, callback) => {
          if (!formModel.id && !value) {
            callback(new Error('请输入初始密码'))
            return
          }
          callback()
        },
        trigger: 'blur'
      }
    ],
    realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
    status: [{ required: true, message: '请选择状态', trigger: 'change' }]
  }

  const onSubmit = async () => {
    const valid = await formRef.value.validate()
    if (!valid || loading.value) return
    loading.value = true
    try {
      const payload = { ...formModel }
      if (payload.id) {
        delete payload.mobilePwd
        await systemApi.sysUserEdit(payload)
        ElMessage.success('编辑成功')
      } else {
        payload.mobilePwdEncrypt = encrypt(payload.mobilePwd)
        delete payload.mobilePwd
        await systemApi.sysUserSave(payload)
        ElMessage.success('新增成功')
      }
      emit('refresh')
      onClose()
    } finally {
      loading.value = false
    }
  }

  const onOpen = (item, depts = []) => {
    deptOptions.value = depts
    Object.assign(formModel, formDefault)
    if (item) {
      Object.assign(formModel, item)
      formModel.mobilePwd = ''
    }
    visible.value = true
  }

  const onClose = () => {
    visible.value = false
    Object.assign(formModel, formDefault)
    formRef.value?.clearValidate()
  }

  defineExpose({ onOpen })
</script>
