<template>
  <div class="payment-history">
    <el-card>
      <template #header>
        <span class="card-title">缴费历史</span>
      </template>
      
      <el-table :data="historyList" v-loading="loading" stripe>
        <el-table-column prop="id" label="缴费编号" width="120"></el-table-column>
        <el-table-column prop="billId" label="关联账单" width="100"></el-table-column>
        <el-table-column prop="feeTypeName" label="费用类型" width="120">
          <template #default="scope">
            <el-tag type="primary">{{ scope.row.feeTypeName }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="billingPeriod" label="账单周期" width="120"></el-table-column>
        <el-table-column prop="amount" label="支付金额" width="120">
          <template #default="scope">
            <span style="color: #67C23A; font-weight: bold;">¥{{ scope.row.amount }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="paymentMethod" label="支付方式" width="120">
          <template #default="scope">
            {{ getPaymentMethodText(scope.row.paymentMethod) }}
          </template>
        </el-table-column>
        <el-table-column prop="transactionId" label="交易流水号" min-width="200"></el-table-column>
        <el-table-column prop="paidAt" label="支付时间" width="180">
          <template #default="scope">
            {{ formatDate(scope.row.paidAt) }}
          </template>
        </el-table-column>
      </el-table>
      
      <el-empty v-if="!loading && historyList.length === 0" description="暂无缴费记录"></el-empty>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getMyPaymentHistory } from '../api/payment'

const loading = ref(false)
const historyList = ref([])

const paymentMethodMap = {
  ALIPAY: '支付宝',
  WECHAT: '微信支付',
  CARD: '银行卡',
  CASH: '现金'
}

function getPaymentMethodText(method) {
  return paymentMethodMap[method] || method
}

function formatDate(dateStr) {
  if (!dateStr) return '-'
  const date = new Date(dateStr)
  return date.toLocaleString('zh-CN')
}

async function fetchData() {
  loading.value = true
  try {
    const response = await getMyPaymentHistory()
    historyList.value = response.data || []
  } catch (error) {
    console.error('获取缴费历史失败:', error)
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  fetchData()
})
</script>

<style scoped>
.payment-history {
  padding: 0;
}

.card-title {
  font-weight: bold;
  font-size: 16px;
}
</style>
