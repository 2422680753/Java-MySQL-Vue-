<template>
  <div class="payment-list">
    <el-card>
      <template #header>
        <div class="card-header">
          <span class="card-title">账单管理</span>
          <el-select v-model="statusFilter" placeholder="状态筛选" clearable style="width: 150px;" @change="filterByStatus">
            <el-option label="待支付" value="PENDING"></el-option>
            <el-option label="已支付" value="PAID"></el-option>
            <el-option label="已逾期" value="OVERDUE"></el-option>
          </el-select>
        </div>
      </template>
      
      <el-table :data="filteredList" v-loading="loading" stripe>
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
            <span :style="{ color: scope.row.status === 'PAID' ? '#67C23A' : '#F56C6C', fontWeight: 'bold' }">
              ¥{{ scope.row.amount }}
            </span>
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
        <el-table-column prop="paidAt" label="支付时间" width="180">
          <template #default="scope">
            {{ formatDate(scope.row.paidAt) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="scope">
            <el-button type="primary" link @click="viewDetail(scope.row.id)">详情</el-button>
            <el-button 
              type="success" 
              link 
              @click="payNow(scope.row)"
              v-if="scope.row.status === 'PENDING'"
            >
              缴费
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      
      <el-empty v-if="!loading && paymentList.length === 0" description="暂无账单"></el-empty>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getMyBills } from '../api/payment'

const router = useRouter()

const loading = ref(false)
const paymentList = ref([])
const statusFilter = ref('')

const filteredList = computed(() => {
  if (!statusFilter.value) return paymentList.value
  return paymentList.value.filter(item => item.status === statusFilter.value)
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

function payNow(bill) {
  router.push('/payment/pending')
}

function filterByStatus() {
  // 过滤逻辑在 computed 中处理
}

async function fetchData() {
  loading.value = true
  try {
    const response = await getMyBills()
    paymentList.value = response.data || []
  } catch (error) {
    console.error('获取账单列表失败:', error)
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  fetchData()
})
</script>

<style scoped>
.payment-list {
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
</style>
