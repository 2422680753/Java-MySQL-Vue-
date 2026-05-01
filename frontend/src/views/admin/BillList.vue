<template>
  <div class="admin-bill-list">
    <el-card>
      <template #header>
        <div class="card-header">
          <span class="card-title">账单管理</span>
          <el-button type="primary" @click="$router.push('/admin/bill/create')">
            <el-icon><Plus /></el-icon>
            创建账单
          </el-button>
        </div>
      </template>
      
      <el-table :data="billList" v-loading="loading" stripe>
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
        <el-table-column prop="createdAt" label="创建时间" width="180">
          <template #default="scope">
            {{ formatDate(scope.row.createdAt) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="scope">
            <el-button type="primary" link @click="viewDetail(scope.row.id)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>
      
      <el-empty v-if="!loading && billList.length === 0" description="暂无账单"></el-empty>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getAllBills } from '../api/payment'

const router = useRouter()

const loading = ref(false)
const billList = ref([])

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

async function fetchData() {
  loading.value = true
  try {
    const response = await getAllBills()
    billList.value = response.data || []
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
.admin-bill-list {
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
