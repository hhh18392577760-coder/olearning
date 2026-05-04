<template>
  <el-dialog :append-to-body="true" :model-value="visible" :title="formModel.id ? '修改菜单' : '添加菜单'" width="720px" center align-center :destroy-on-close="true" @close="onClose">
    <el-form ref="formRef" :model="formModel" :rules="rules" label-width="96px" @submit.prevent>
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="类型" prop="menuType">
            <enum-radio v-model="formModel.menuType" :enum-name="'MenuTypeEnum'" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="客户端" prop="clientType">
            <el-select v-model="formModel.clientType" class="form-group">
              <el-option label="管理端" value="ADMIN" />
              <el-option label="学员端" value="LEARNER" />
            </el-select>
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="名称" prop="menuName">
            <el-input v-model="formModel.menuName" class="form-group" maxlength="50" show-word-limit />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="编码" prop="menuCode">
            <el-input v-model="formModel.menuCode" class="form-group" maxlength="80" placeholder="system:user:list" show-word-limit />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item v-if="formModel.menuType === 2" label="路径" prop="path">
            <el-input v-model="formModel.path" class="form-group" maxlength="80" show-word-limit />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item v-if="formModel.menuType === 2" label="组件" prop="component">
            <el-input v-model="formModel.component" class="form-group" maxlength="120" show-word-limit />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item v-if="formModel.menuType === 2" label="路由名" prop="routeName">
            <el-input v-model="formModel.routeName" class="form-group" maxlength="80" show-word-limit />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="状态" prop="status">
            <el-select v-model="formModel.status" class="form-group">
              <el-option label="启用" value="ACTIVE" />
              <el-option label="禁用" value="DISABLED" />
            </el-select>
          </el-form-item>
        </el-col>
      </el-row>

      <el-form-item v-if="formModel.menuType !== 1" label="前端权限" prop="permission">
        <el-input v-model="formModel.permission" class="form-group" maxlength="120" placeholder="sys:user:save" show-word-limit />
      </el-form-item>
      <el-form-item v-if="formModel.menuType !== 1" label="后端接口" prop="apis">
        <el-input v-model="formModel.apis" class="form-group" type="textarea" maxlength="1000" show-word-limit />
      </el-form-item>
      <el-form-item v-if="formModel.menuType === 2" label="显示方式" prop="isShow">
        <el-switch v-model="formModel.isShow" inline-prompt active-text="菜单" inactive-text="路由" />
      </el-form-item>
      <el-form-item v-if="formModel.parentId === '0' || formModel.parentId === 0" label="图标" prop="menuIcon">
        <icon :name="formModel.menuIcon" />
        <el-button link type="primary" @click="handleIcon">&nbsp;&nbsp;选择图标</el-button>
        <selector-svg v-if="iconVisible" :visible="iconVisible" @update="handleUpdateIcon" @close="onCloseIcon" />
      </el-form-item>
      <el-row :gutter="16">
        <el-col :span="12">
          <el-form-item label="排序" prop="sort">
            <el-input-number v-model="formModel.sort" :min="0" controls-position="right" />
          </el-form-item>
        </el-col>
      </el-row>
    </el-form>
    <template #footer>
      <div class="dialog-footer">
        <el-button @click="onClose()">取消</el-button>
        <el-button type="primary" @click="onSubmit()">确定</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
  import { ElMessage } from 'element-plus'
  import { reactive, ref } from 'vue'
  import { systemApi } from '@/api/system'
  import EnumRadio from '@/components/Enum/Radio/index.vue'
  import SelectorSvg from '@/components/Selector/Svg/index.vue'

  const iconVisible = ref(false)
  const handleIcon = () => {
    iconVisible.value = true
  }
  const handleUpdateIcon = (icon) => {
    formModel.menuIcon = icon
    onCloseIcon()
  }
  const onCloseIcon = () => {
    iconVisible.value = false
  }

  const formRef = ref()
  const rules = {
    menuType: [{ required: true, message: '不能为空', trigger: 'blur' }],
    clientType: [{ required: true, message: '不能为空', trigger: 'change' }],
    menuName: [{ required: true, message: '不能为空', trigger: 'blur' }],
    menuCode: [{ required: true, message: '不能为空', trigger: 'blur' }],
    status: [{ required: true, message: '不能为空', trigger: 'change' }]
  }

  const loading = ref(false)
  const emit = defineEmits(['refresh'])
  const formDefault = {
    id: undefined,
    parentId: '0',
    menuType: 1,
    clientType: 'ADMIN',
    menuName: undefined,
    menuCode: undefined,
    routeName: undefined,
    menuIcon: undefined,
    path: undefined,
    component: undefined,
    permission: undefined,
    apis: undefined,
    isShow: true,
    status: 'ACTIVE',
    statusId: 1,
    sort: 1
  }
  const formModel = reactive({ ...formDefault })

  const onSubmit = async () => {
    const valid = await formRef.value.validate()
    if (!valid) return

    if (loading.value === true) {
      ElMessage.warning('正在处理...')
      return
    }
    loading.value = true
    try {
      const payload = {
        ...formModel,
        statusId: formModel.status === 'ACTIVE' ? 1 : 0
      }
      if (formModel.id) {
        await systemApi.sysMenuEdit(payload)
        ElMessage.success('修改成功')
      } else {
        await systemApi.sysMenuSave(payload)
        ElMessage.success('添加成功')
      }
      emit('refresh')
      onClose()
    } finally {
      loading.value = false
    }
  }

  const visible = ref(false)
  const onOpen = (item, parentId) => {
    Object.assign(formModel, formDefault)
    if (item) {
      Object.assign(formModel, item, {
        status: item.status || (item.statusId === 1 ? 'ACTIVE' : 'DISABLED')
      })
    }
    if (parentId !== undefined && parentId !== null) {
      formModel.parentId = parentId
    }
    visible.value = true
  }
  defineExpose({ onOpen })
  const onClose = () => {
    visible.value = false
    Object.assign(formModel, formDefault)
  }
</script>
