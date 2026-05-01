<template>
  <div class="create-bill">
    <el-card>
      <template #header>
        <span class="card-title">创建账单</span>
      </template>
      
      <el-form ref="formRef" :model="form" :rules="rules" label-width="120px" class="bill-form">
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="房间号" prop="roomNumber">
              <el-input v-model="form.roomNumber" placeholder="请输入房间号"></el-input>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="费用类型" prop="feeTypeId">
              <el-select v-model="form.feeTypeId" placeholder="请选择费用类型" style="width: 100%;">
                <el-option
                  v-for="fee in feeTypes"
                  :key="fee.id"
                  :label="fee.name"
                  :value="fee.id"
                ></el-option>
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="账单周期" prop="billingPeriod">
              <el-input v-model="form.billingPeriod" placeholder="如：2024-01"></el-input>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="金额" prop="amount">
              <el-input-number 
                v-model="form.amount" 
                :min="0" 
                :precision="2" 
                style="width: 100%;"
                placeholder="请输入金额"
              ></el-input-number>
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-form-item label="到期日期" prop="dueDate">
          <el-date-picker
            v-model="form.dueDate"
            type="date"
            placeholder="选择到期日期"
            style="width: 100%;"
            value-format="YYYY-MM-DD"
          ></el-date-picker>
        </el-form-item>
        
        <el-divider content-position="left">账单明细（可选）</el-divider>
        
        <el-table :data="form.details" border style="width: 100%;">
          <el-table-column label="项目名称" width="200">
            <template #default="scope">
              <el-input v-model="scope.row.itemName" placeholder="项目名称"></el-input>
            </template>
          </el-table-column>
          <el-table-column label="单价" width="150">
            <template #default="scope">
              <el-input-number v-model="scope.row.unitPrice" :min="0" :precision="2" style="width: 100%;"></el-input-number>
            </template>
          </el-table-column>
          <el-table-column label="数量" width="150">
            <template #default="scope">
              <el-input-number v-model="scope.row.quantity" :min="0" :precision="2" style="width: 100%;"></el-input-number>
            </template>
          </el-table-column>
          <el-table-column label="金额" width="150">
            <template #default="scope">
              <el-input-number v-model="scope.row.amount" :min="0" :precision="2" style="width: 100%;"></el-input-number>
            </template>
          </el-table-column>
          <el-table-column label="操作">
            <template #default="scope">
              <el-button type="danger" link @click="removeDetail(scope.$index)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
        
        <el-button type="primary" link style="margin-top: 10px;" @click="addDetail">
          <el-icon><Plus /></el-icon>
          添加明细
        </el-button>
        
        <el-form-item style="margin-top: 30px;">
          <el-button type="primary" :loading="loading" @click="handleSubmit">创建账单</el-button>
          <el-button @click="resetForm">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { createBill, getAllFeeTypes } from '../api/payment'

const router = useRouter()

const formRef = ref(null)
const loading = ref(false)
const feeTypes = ref([])

const form = reactive({
  roomNumber: '',
  feeTypeId: null,
  billingPeriod: '',
  amount: 0,
  dueDate: '',
  details: []
})

const rules = {
  roomNumber: [{ required: true, message: '请输入房间号', trigger: 'blur' }],
  feeTypeId: [{ required: true, message: '请选择费用类型', trigger: 'change' }],
  billingPeriod: [{ required: true, message: '请输入账单周期', trigger: 'blur' }],
  amount: [{ required: true, message: '请输入金额', trigger: 'blur' }]
}

function addDetail() {
  form.details.push({
    itemName: '',
    unitPrice: 0,
    quantity: 0,
    amount: 0
  })
}

function removeDetail(index) {
  form.details.splice(index, 1)
}

function resetForm() {
  formRef.value?.resetFields()
  form.details = []
}

async function handleSubmit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    await createBill({
      roomNumber: form.roomNumber,
      feeTypeId: form.feeTypeId,
      billingPeriod: form.billingPeriod,
      amount: form.amount,
      dueDate: form.dueDate,
      details: form.details.filter(d => d.itemName.trim())
    })
    ElMessage.success('账单创建成功')
    router.push('/admin/bills')
  } catch (error) {
    ElMessage.error(error.message || '创建失败')
  } finally {
    loading.value = false
  }
}

async function fetchFeeTypes() {
  try {
    const response = await getAllFeeTypes()
    feeTypes.value = response.data || []
  } catch (error) {
    console.error('获取费用类型失败:', error)
  }
}

onMounted(() => {
  fetchFeeTypes()
})
</script>

<style scoped>
.create-bill {
  padding: 0;
}

.card-title {
  font-weight: bold;
  font-size: 16px;
}

.bill-form {
  max-width: 800px;
  padding: 20px 0;
}
</style>
