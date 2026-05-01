<template>
  <div class="work-order-list">
    <el-card>
      <template #header>
        <div class="card-header">
          <span class="card-title">所有工单</span>
          <el-select v-model="statusFilter" placeholder="状态筛选" clearable style="width: 150px;" @change="filterByStatus">
            <el-option label="已分配" value="ASSIGNED"></el-option>
            <el-option label="处理中" value="IN_PROGRESS"></el-option>
            <el-option label="已完成" value="COMPLETED"></el-option>
          </el-select>
        </div>
      </template>
      
      <el-table :data="filteredList" v-loading="loading" stripe>
        <el-table-column prop="id" label="工单编号" width="100">
          <template #default="scope">
            {{ scope.row.workOrder?.id || '-' }}
          </template>
        </el-table-column>
        <el-table-column prop="title" label="报修标题" min-width="200"></el-table-column>
        <el-table-column label="业主" width="120">
          <template #default="scope">
            {{ scope.row.owner?.realName }}
          </template>
        </el-table-column>
        <el-table-column label="分配人员" width="120">
          <template #default="scope">
            {{ scope.row.workOrder?.assignedTo?.realName || '-' }}
          </template>
        </el-table-column>
        <el-table-column prop="priority" label="优先级" width="100">
          <template #default="scope">
            <el-tag :type="getPriorityType(scope.row.priority)">
              {{ getPriorityText(scope.row.priority) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="工单状态" width="120">
          <template #default="scope">
            <el-tag :type="getWorkOrderStatusType(scope.row.workOrder?.status || scope.row.status)">
              {{ getWorkOrderStatusText(scope.row.workOrder?.status || scope.row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="180">
          <template #default="scope">
            {{ formatDate(scope.row.createdAt) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="scope">
            <el-button type="primary" link @click="viewDetail(scope.row.id)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>
      
      <el-empty v-if="!loading && workOrderList.length === 0" description="暂无工单"></el-empty>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getAllRepairOrders } from '../api/repair'

const router = useRouter()

const loading = ref(false)
const workOrderList = ref([])
const statusFilter = ref('')

const filteredList = computed(() => {
  if (!statusFilter.value) return workOrderList.value
  return workOrderList.value.filter(item => {
    const status = item.workOrder?.status || item.status
    return status === statusFilter.value
  })
})

const priorityMap = {
  LOW: { text: '低', type: 'info' },
  MEDIUM: { text: '中', type: 'warning' },
  HIGH: { text: '高', type: 'danger' }
}

const workOrderStatusMap = {
  PENDING: { text: '待处理', type: 'warning' },
  ASSIGNED: { text: '已分配', type: 'primary' },
  IN_PROGRESS: { text: '处理中', type: 'warning' },
  COMPLETED: { text: '已完成', type: 'success' },
  CANCELLED: { text: '已取消', type: 'danger' }
}

function getPriorityText(priority) {
  return priorityMap[priority]?.text || priority
}

function getPriorityType(priority) {
  return priorityMap[priority]?.type || 'info'
}

function getWorkOrderStatusText(status) {
  return workOrderStatusMap[status]?.text || status
}

function getWorkOrderStatusType(status) {
  return workOrderStatusMap[status]?.type || 'info'
}

function formatDate(dateStr) {
  if (!dateStr) return '-'
  const date = new Date(dateStr)
  return date.toLocaleString('zh-CN')
}

function viewDetail(id) {
  router.push(`/repair/detail/${id}`)
}

function filterByStatus() {
  // 过滤逻辑在 computed 中处理
}

async function fetchData() {
  loading.value = true
  try {
    const response = await getAllRepairOrders()
    workOrderList.value = response.data || []
  } catch (error) {
    console.error('获取工单列表失败:', error)
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  fetchData()
})
</script>

<style scoped>
.work-order-list {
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
