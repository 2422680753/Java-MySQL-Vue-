<template>
  <div class="repair-list">
    <el-card>
      <template #header>
        <div class="card-header">
          <span class="card-title">我的报修</span>
          <el-button type="primary" @click="$router.push('/repair/create')">
            <el-icon><Plus /></el-icon>
            提交报修
          </el-button>
        </div>
      </template>
      
      <el-table :data="repairList" v-loading="loading" stripe>
        <el-table-column prop="id" label="编号" width="80"></el-table-column>
        <el-table-column prop="title" label="标题" min-width="200"></el-table-column>
        <el-table-column prop="priority" label="优先级" width="100">
          <template #default="scope">
            <el-tag :type="getPriorityType(scope.row.priority)">
              {{ getPriorityText(scope.row.priority) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="120">
          <template #default="scope">
            <el-tag :type="getStatusType(scope.row.status)">
              {{ getStatusText(scope.row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="location" label="位置" width="150"></el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="180">
          <template #default="scope">
            {{ formatDate(scope.row.createdAt) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="scope">
            <el-button type="primary" link @click="viewDetail(scope.row.id)">
              查看详情
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      
      <el-empty v-if="!loading && repairList.length === 0" description="暂无报修记录">
        <el-button type="primary" @click="$router.push('/repair/create')">去提交报修</el-button>
      </el-empty>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getMyRepairOrders } from '../api/repair'

const router = useRouter()

const loading = ref(false)
const repairList = ref([])

const priorityMap = {
  LOW: { text: '低', type: 'info' },
  MEDIUM: { text: '中', type: 'warning' },
  HIGH: { text: '高', type: 'danger' }
}

const statusMap = {
  PENDING: { text: '待处理', type: 'warning' },
  ASSIGNED: { text: '已分配', type: 'primary' },
  IN_PROGRESS: { text: '处理中', type: 'info' },
  COMPLETED: { text: '已完成', type: 'success' },
  CANCELLED: { text: '已取消', type: 'danger' }
}

function getPriorityText(priority) {
  return priorityMap[priority]?.text || priority
}

function getPriorityType(priority) {
  return priorityMap[priority]?.type || 'info'
}

function getStatusText(status) {
  return statusMap[status]?.text || status
}

function getStatusType(status) {
  return statusMap[status]?.type || 'info'
}

function formatDate(dateStr) {
  if (!dateStr) return '-'
  const date = new Date(dateStr)
  return date.toLocaleString('zh-CN')
}

function viewDetail(id) {
  router.push(`/repair/detail/${id}`)
}

async function fetchData() {
  loading.value = true
  try {
    const response = await getMyRepairOrders()
    repairList.value = response.data || []
  } catch (error) {
    console.error('获取报修列表失败:', error)
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  fetchData()
})
</script>

<style scoped>
.repair-list {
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
