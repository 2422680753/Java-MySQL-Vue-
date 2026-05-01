<template>
  <div class="pending-payment-list">
    <el-card>
      <template #header>
        <span class="card-title">待缴费</span>
      </template>
      
      <el-table :data="paymentList" v-loading="loading" stripe>
        <el-table-column prop="id" label="账单编号" width="100"></el-table-column>
        <el-table-column prop="feeTypeName" label="费用类型" width="120">
          <template #default="scope">
            <el-tag :type="getFeeTypeColor(scope.row.feeTypeCode)">
              {{ scope.row.feeTypeName }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="billingPeriod" label="账单周期" width="120"></el-table-column>
        <el-table-column prop="amount" label="金额" width="120">
          <template #default="scope">
            <span style="color: #F56C6C; font-weight: bold;">¥{{ scope.row.amount }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template #default="scope">
            <el-tag :type="getStatusType(scope.row.status)">
              {{ getStatusText(scope.row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="dueDate" label="到期日期" width="120">
          <template #default="scope">
            {{ scope.row.dueDate || '-' }}
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="180">
          <template #default="scope">
            {{ formatDate(scope.row.createdAt) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="scope">
            <el-button type="primary" link @click="viewDetail(scope.row.id)">详情</el-button>
            <el-button type="success" link @click="openPayDialog(scope.row)">缴费</el-button>
          </template>
        </el-table-column>
      </el-table>
      
      <el-empty v-if="!loading && paymentList.length === 0" description="暂无待缴费账单"></el-empty>
    </el-card>

    <el-dialog v-model="payDialogVisible" title="确认缴费" width="500px">
      <el-descriptions :column="1" border v-if="currentBill">
        <el-descriptions-item label="账单编号">{{ currentBill.id }}</el-descriptions-item>
        <el-descriptions-item label="费用类型">{{ currentBill.feeTypeName }}</el-descriptions-item>
        <el-descriptions-item label="账单周期">{{ currentBill.billingPeriod }}</el-descriptions-item>
        <el-descriptions-item label="应缴金额">
          <span style="color: #F56C6C; font-size: 24px; font-weight: bold;">¥{{ currentBill.amount }}</span>
        </el-descriptions-item>
      </el-descriptions>
      
      <el-form :model="payForm" label-width="100px" style="margin-top: 20px;">
        <el-form-item label="支付方式">
          <el-radio-group v-model="payForm.paymentMethod">
            <el-radio value="ALIPAY">
              <el-icon style="font-size: 20px; color: #1677FF;"><Money /></el-icon>
              支付宝
            </el-radio>
            <el-radio value="WECHAT">
              <el-icon style="font-size: 20px; color: #07C160;"><ChatDotRound /></el-icon>
              微信支付
            </el-radio>
            <el-radio value="CARD">
              <el-icon style="font-size: 20px; color: #606266;"><CreditCard /></el-icon>
              银行卡
            </el-radio>
            <el-radio value="CASH">
              <el-icon style="font-size: 20px; color: #E6A23C;"><Coin /></el-icon>
              现金
            </el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="payDialogVisible = false">取消</el-button>
          <el-button type="primary" :loading="payLoading" @click="handlePay">确认支付</el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getMyPendingBills, payBill } from '../api/payment'

const router = useRouter()

const loading = ref(false)
const payLoading = ref(false)
const paymentList = ref([])
const payDialogVisible = ref(false)
const currentBill = ref(null)

const payForm = reactive({
  paymentMethod: 'ALIPAY'
})

const statusMap = {
  PENDING: { text: '待支付', type: 'warning' },
  PAID: { text: '已支付', type: 'success' },
  OVERDUE: { text: '已逾期', type: 'danger' }
}

const feeTypeColorMap = {
  PROPERTY_FEE: 'primary',
  WATER_FEE: 'info',
  ELECTRICITY_FEE: 'warning'
}

function getStatusText(status) {
  return statusMap[status]?.text || status
}

function getStatusType(status) {
  return statusMap[status]?.type || 'info'
}

function getFeeTypeColor(code) {
  return feeTypeColorMap[code] || 'info'
}

function formatDate(dateStr) {
  if (!dateStr) return '-'
  const date = new Date(dateStr)
  return date.toLocaleString('zh-CN')
}

function viewDetail(id) {
  router.push(`/payment/detail/${id}`)
}

function openPayDialog(bill) {
  currentBill.value = bill
  payForm.paymentMethod = 'ALIPAY'
  payDialogVisible.value = true
}

async function handlePay() {
  try {
    await ElMessageBox.confirm(`确认支付 ¥${currentBill.value.amount} 元？`, '提示', {
      confirmButtonText: '确定支付',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    return
  }

  payLoading.value = true
  try {
    await payBill({
      billId: currentBill.value.id,
      paymentMethod: payForm.paymentMethod
    })
    ElMessage.success('支付成功')
    payDialogVisible.value = false
    fetchData()
  } catch (error) {
    ElMessage.error(error.message || '支付失败')
  } finally {
    payLoading.value = false
  }
}

async function fetchData() {
  loading.value = true
  try {
    const response = await getMyPendingBills()
    paymentList.value = response.data || []
  } catch (error) {
    console.error('获取待缴费列表失败:', error)
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  fetchData()
})
</script>

<style scoped>
.pending-payment-list {
  padding: 0;
}

.card-title {
  font-weight: bold;
  font-size: 16px;
}
</style>
