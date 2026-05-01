<template>
  <div class="create-repair">
    <el-card>
      <template #header>
        <span class="card-title">提交报修</span>
      </template>
      
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px" class="repair-form">
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" placeholder="请输入报修标题" maxlength="100" show-word-limit></el-input>
        </el-form-item>
        
        <el-form-item label="描述" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            placeholder="请详细描述报修内容"
            :rows="5"
            maxlength="500"
            show-word-limit
          ></el-input>
        </el-form-item>
        
        <el-form-item label="优先级" prop="priority">
          <el-radio-group v-model="form.priority">
            <el-radio value="LOW">低</el-radio>
            <el-radio value="MEDIUM">中</el-radio>
            <el-radio value="HIGH">高</el-radio>
          </el-radio-group>
        </el-form-item>
        
        <el-form-item label="位置" prop="location">
          <el-input v-model="form.location" placeholder="请输入报修位置"></el-input>
        </el-form-item>
        
        <el-form-item label="上传图片">
          <el-upload
            class="image-uploader"
            action="#"
            :auto-upload="false"
            :on-change="handleImageChange"
            :on-remove="handleImageRemove"
            list-type="picture-card"
            :limit="5"
            :file-list="fileList"
          >
            <el-icon class="avatar-uploader-icon"><Plus /></el-icon>
            <template #tip>
              <div class="el-upload__tip">只能上传jpg/png文件，且不超过5张</div>
            </template>
          </el-upload>
        </el-form-item>
        
        <el-form-item>
          <el-button type="primary" :loading="loading" @click="handleSubmit">提交</el-button>
          <el-button @click="$router.back()">取消</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { createRepairOrder, uploadImage } from '../api/repair'

const router = useRouter()

const formRef = ref(null)
const loading = ref(false)
const fileList = ref([])

const form = reactive({
  title: '',
  description: '',
  priority: 'MEDIUM',
  location: '',
  imageUrls: []
})

const rules = {
  title: [{ required: true, message: '请输入报修标题', trigger: 'blur' }],
  description: [{ required: true, message: '请输入报修描述', trigger: 'blur' }],
  priority: [{ required: true, message: '请选择优先级', trigger: 'change' }]
}

async function handleImageChange(file) {
  const isJPG = file.raw.type === 'image/jpeg' || file.raw.type === 'image/png'
  const isLt2M = file.size / 1024 / 1024 < 2

  if (!isJPG) {
    ElMessage.error('图片只能是 JPG 或 PNG 格式!')
    fileList.value = fileList.value.filter(item => item.uid !== file.uid)
    return
  }
  if (!isLt2M) {
    ElMessage.error('图片大小不能超过 2MB!')
    fileList.value = fileList.value.filter(item => item.uid !== file.uid)
    return
  }

  try {
    const response = await uploadImage(file.raw)
    file.url = response.data
    form.imageUrls.push(response.data)
  } catch (error) {
    ElMessage.error('图片上传失败')
    fileList.value = fileList.value.filter(item => item.uid !== file.uid)
  }
}

function handleImageRemove(file) {
  const index = form.imageUrls.indexOf(file.url)
  if (index > -1) {
    form.imageUrls.splice(index, 1)
  }
}

async function handleSubmit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  try {
    await ElMessageBox.confirm('确认提交报修单？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    return
  }

  loading.value = true
  try {
    await createRepairOrder({
      title: form.title,
      description: form.description,
      priority: form.priority,
      location: form.location,
      imageUrls: form.imageUrls
    })
    ElMessage.success('报修单提交成功')
    router.push('/repair')
  } catch (error) {
    ElMessage.error(error.message || '提交失败')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.create-repair {
  padding: 0;
}

.card-title {
  font-weight: bold;
  font-size: 16px;
}

.repair-form {
  max-width: 800px;
  padding: 20px 0;
}

.image-uploader :deep(.el-upload) {
  border: 1px dashed var(--el-border-color);
  border-radius: 6px;
  cursor: pointer;
  position: relative;
  overflow: hidden;
  transition: var(--el-transition-duration-fast);
}

.image-uploader :deep(.el-upload:hover) {
  border-color: var(--el-color-primary);
}

.avatar-uploader-icon {
  font-size: 28px;
  color: #8c939d;
  width: 148px;
  height: 148px;
  text-align: center;
  line-height: 148px;
}
</style>
