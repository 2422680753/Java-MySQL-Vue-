<template>
  <div class="payment-detail">
    <el-card>
      <template #header>
        <div class="card-header">
          <span class="card-title">账单详情</span>
          <el-button @click="$router.back()">返回</el-button>
        </div>
      </template>
      
      <el-descriptions :column="2" border v-if="billData" class="detail-desc">
        <el-descriptions-item label="账单编号">{{ billData.id }}</el-descriptions-item>
        <el-descriptions-item label="费用类型">
          <el-tag :type="getFeeTypeColor(billData.feeTypeCode)">
            {{ billData.feeTypeName }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="账单周期">{{ billData.billingPeriod }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="getStatusType(billData.status)">
            {{ getStatusText(billData.status) }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="金额">
          <span style="color: #F56C6C; font-size: 20px; font-weight: bold;">¥{{ billData.amount }}</span>
        </el-descriptions-item>
        <el-descriptions-item label="到期日期">{{ billData.dueDate || '-' }}</el-descriptions-item>
        <el-descriptions-item label="创建时间">{{ formatDate(billData.createdAt) }}</el-descriptions-item>
        <el-descriptions-item label="支付时间">{{ formatDate(billData.paidAt) }}</el-descriptions-item>
      </el-descriptions>
      
      <el-divider content-position="left">账单明细</el-divider>
      <el-table :data="billData?.details || []" stripe>
        <el-table-column prop="itemName" label="项目名称"></el-table-column>
        <el-table-column prop="unitPrice" label="单价" width="150">
          <template #default="scope">
            {{ scope.row.unitPrice ? '¥' + scope.row.unitPrice : '-' }}
          </template>
        </el-table-column>
        <el-table-column prop="quantity" label="数量" width="120">
          <template #default="scope">
            {{ scope.row.quantity || '-' }}
          </template>
        </el-table-column>
        <el-table-column prop="amount" label="金额" width="150">
          <template #default="scope">
            <span style="color: #F56C6C; font-weight: bold;">¥{{ scope.row.amount }}</span>
          </template>
        </el-table-column>
      </el-table>
      
      <div class="action-bar" v-if="billData?.status === 'PENDING'">
        <el-button type="primary" size="large" @click="payNow">
          <el-icon><Wallet /></el-icon>
          立即缴费 ¥{{ billData.amount }}
        </el-button>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getBillDetail, payBill } from '../api/payment'

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const payLoading = ref(false)
const billData = ref(null)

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

async function payNow() {
  try {
    await ElMessageBox.confirm(`确认支付 ¥${billData.value.amount} 元？`, '提示', {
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
      billId: billData.value.id,
      paymentMethod: 'ALIPAY'
    })
    ElMessage.success('支付成功')
    fetchData()
  } catch (error) {
    ElMessage.error(error.message || '支付失败')
  } finally {
    payLoading.value = false
  }
}

async function fetchData() {
  const id = route.params.id
  if (!id) return

  loading.value = true
  try {
    const response = await getBillDetail(id)
    billData.value = response.data
  } catch (error) {
    console.error('获取账单详情失败:', error)
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  fetchData()
})
</script>

<style scoped>
.payment-detail {
  padding: 0;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.card-title {
  font-weight: bold;
  font-size: 16px;
}

.detail-desc {
  margin-bottom: 20px;
}

.action-bar {
  margin-top: 30px;
  text-align: center;
}
</style>
