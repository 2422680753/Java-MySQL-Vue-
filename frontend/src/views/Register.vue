<template>
  <div class="register-container">
    <div class="register-box">
      <div class="register-header">
        <el-icon :size="48"><OfficeBuilding /></el-icon>
        <h2>用户注册</h2>
        <p>创建新账号</p>
      </div>
      
      <el-form ref="registerFormRef" :model="registerForm" :rules="registerRules" class="register-form">
        <el-form-item prop="role">
          <el-radio-group v-model="registerForm.role">
            <el-radio value="OWNER">业主</el-radio>
            <el-radio value="STAFF">物业人员</el-radio>
          </el-radio-group>
        </el-form-item>
        
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item prop="username">
              <el-input v-model="registerForm.username" placeholder="用户名" prefix-icon="User"></el-input>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item prop="realName">
              <el-input v-model="registerForm.realName" placeholder="真实姓名" prefix-icon="User"></el-input>
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item prop="password">
              <el-input v-model="registerForm.password" type="password" placeholder="密码" prefix-icon="Lock" show-password></el-input>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item prop="confirmPassword">
              <el-input v-model="registerForm.confirmPassword" type="password" placeholder="确认密码" prefix-icon="Lock" show-password></el-input>
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item prop="phone">
              <el-input v-model="registerForm.phone" placeholder="手机号" prefix-icon="Phone"></el-input>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item prop="email">
              <el-input v-model="registerForm.email" placeholder="邮箱（选填）" prefix-icon="Message"></el-input>
            </el-form-item>
          </el-col>
        </el-row>
        
        <div v-if="registerForm.role === 'OWNER'" class="owner-info">
          <el-divider content-position="left">业主信息</el-divider>
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item prop="roomNumber">
                <el-input v-model="registerForm.roomNumber" placeholder="房间号" prefix-icon="House"></el-input>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item prop="floor">
                <el-input v-model.number="registerForm.floor" placeholder="楼层" prefix-icon="Grid" type="number"></el-input>
              </el-form-item>
            </el-col>
          </el-row>
          <el-form-item prop="building">
            <el-input v-model="registerForm.building" placeholder="楼栋" prefix-icon="OfficeBuilding"></el-input>
          </el-form-item>
        </div>
        
        <div v-if="registerForm.role === 'STAFF'" class="staff-info">
          <el-divider content-position="left">物业人员信息</el-divider>
          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item prop="department">
                <el-input v-model="registerForm.department" placeholder="部门" prefix-icon="OfficeBuilding"></el-input>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item prop="position">
                <el-input v-model="registerForm.position" placeholder="职位" prefix-icon="User"></el-input>
              </el-form-item>
            </el-col>
          </el-row>
        </div>
        
        <el-form-item>
          <el-button type="primary" class="register-btn" :loading="loading" @click="handleRegister">
            注册
          </el-button>
        </el-form-item>
        
        <div class="register-footer">
          <span>已有账号？</span>
          <router-link to="/login" class="login-link">立即登录</router-link>
        </div>
      </el-form>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { register } from '../api/auth'
import { ElMessage } from 'element-plus'

const router = useRouter()

const registerFormRef = ref(null)
const loading = ref(false)

const validateConfirmPassword = (rule, value, callback) => {
  if (value !== registerForm.password) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const registerForm = reactive({
  username: '',
  password: '',
  confirmPassword: '',
  realName: '',
  phone: '',
  email: '',
  role: 'OWNER',
  roomNumber: '',
  floor: null,
  building: '',
  department: '',
  position: ''
})

const registerRules = {
  role: [{ required: true, message: '请选择角色', trigger: 'change' }],
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  realName: [{ required: true, message: '请输入真实姓名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
  confirmPassword: [
    { required: true, message: '请确认密码', trigger: 'blur' },
    { validator: validateConfirmPassword, trigger: 'blur' }
  ],
  phone: [{ required: true, message: '请输入手机号', trigger: 'blur' }],
  roomNumber: [{ required: true, message: '请输入房间号', trigger: 'blur' }],
  department: [{ required: true, message: '请输入部门', trigger: 'blur' }],
  position: [{ required: true, message: '请输入职位', trigger: 'blur' }]
}

async function handleRegister() {
  const valid = await registerFormRef.value.validate().catch(() => false)
  if (!valid) return
  
  if (registerForm.role === 'OWNER' && !registerForm.roomNumber) {
    ElMessage.warning('请输入房间号')
    return
  }
  
  if (registerForm.role === 'STAFF' && !registerForm.department) {
    ElMessage.warning('请输入部门信息')
    return
  }
  
  loading.value = true
  try {
    const data = {
      username: registerForm.username,
      password: registerForm.password,
      realName: registerForm.realName,
      phone: registerForm.phone,
      email: registerForm.email,
      role: registerForm.role
    }
    
    if (registerForm.role === 'OWNER') {
      data.roomNumber = registerForm.roomNumber
      data.floor = registerForm.floor
      data.building = registerForm.building
    }
    
    if (registerForm.role === 'STAFF') {
      data.department = registerForm.department
      data.position = registerForm.position
    }
    
    await register(data)
    ElMessage.success('注册成功，请登录')
    router.push('/login')
  } catch (error) {
    ElMessage.error(error.message || '注册失败')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.register-container {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px 0;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.register-box {
  width: 600px;
  padding: 40px;
  background: #fff;
  border-radius: 10px;
  box-shadow: 0 10px 40px rgba(0, 0, 0, 0.2);
}

.register-header {
  text-align: center;
  margin-bottom: 30px;
  color: #667eea;
}

.register-header h2 {
  margin: 15px 0 5px;
  font-size: 24px;
  color: #303133;
}

.register-header p {
  color: #909399;
  font-size: 14px;
}

.register-form {
  margin-top: 20px;
}

.owner-info, .staff-info {
  margin-top: 10px;
}

.register-btn {
  width: 100%;
  height: 45px;
  font-size: 16px;
}

.register-footer {
  text-align: center;
  margin-top: 20px;
  font-size: 14px;
  color: #909399;
}

.login-link {
  color: #667eea;
  text-decoration: none;
  margin-left: 5px;
}

.login-link:hover {
  text-decoration: underline;
}
</style>
