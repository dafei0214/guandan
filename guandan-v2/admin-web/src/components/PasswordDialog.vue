<template>
  <el-dialog :model-value="modelValue" title="修改密码" width="460px" :close-on-click-modal="false" @update:model-value="v => emit('update:modelValue', v)" @closed="reset">
    <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
      <el-form-item label="原密码" prop="oldPassword"><el-input v-model="form.oldPassword" type="password" show-password /></el-form-item>
      <el-form-item label="新密码" prop="newPassword">
        <el-input v-model="form.newPassword" type="password" show-password placeholder="6-20位，需包含字母和数字" />
      </el-form-item>
      <el-form-item label="确认密码" prop="confirm"><el-input v-model="form.confirm" type="password" show-password /></el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="emit('update:modelValue', false)">取消</el-button>
      <el-button type="primary" :loading="loading" @click="submit">确定</el-button>
    </template>
  </el-dialog>
</template>
<script setup>
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'
import { put } from '@/api/request'
import { useUserStore } from '@/store/user'
import { clearToken } from '@/utils/auth'

defineProps({ modelValue: Boolean })
const emit = defineEmits(['update:modelValue'])
const router = useRouter()
const formRef = ref()
const loading = ref(false)
const form = reactive({ oldPassword: '', newPassword: '', confirm: '' })
const rules = {
  oldPassword: [{ required: true, message: '请输入原密码' }],
  newPassword: [{ required: true, message: '请输入新密码' }, { pattern: /^(?=.*[A-Za-z])(?=.*\d).{6,20}$/, message: '6-20位，需包含字母和数字' }],
  confirm: [{ required: true, message: '请再次输入新密码' }, { validator: (r, v, cb) => (v === form.newPassword ? cb() : cb(new Error('两次输入不一致'))) }]
}
const reset = () => { formRef.value?.resetFields() }
async function submit() {
  await formRef.value.validate()
  loading.value = true
  try {
    const r = await put('/auth/password', { oldPassword: form.oldPassword, newPassword: form.newPassword })
    ElMessage.success(r.msg)
    emit('update:modelValue', false)
    clearToken()
    useUserStore().$reset()
    router.replace('/login')
  } finally { loading.value = false }
}
</script>
