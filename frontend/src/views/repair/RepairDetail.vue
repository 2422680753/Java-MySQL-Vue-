<template>
  <div class="repair-detail">
    <el-card>
      <template #header>
        <div class="card-header">
          <span class="card-title">报修详情</span>
          <el-button @click="$router.back()">返回</el-button>
        </div>
      </template>
      
      <el-descriptions :column="2" border v-if="repairData" class="detail-desc">
        <el-descriptions-item label="报修编号">{{ repairData.id }}</el-descriptions-item>
        <el-descriptions-item label="优先级">
          <el-tag :type="getPriorityType(repairData.priority)">
            {{ getPriorityText(repairData.priority) }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="标题" :span="2">{{ repairData.title }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="getStatusType(repairData.status)">
            {{ getStatusText(repairData.status) }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="位置">{{ repairData.location || '-' }}</el-descriptions-item>
        <el-descriptions-item label="创建时间">{{ formatDate(repairData.createdAt) }}</el-descriptions-item>
        <el-descriptions-item label="更新时间">{{ formatDate(repairData.updatedAt) }}</el-descriptions-item>
        <el-descriptions-item label="问题描述" :span="2">{{ repairData.description || '-' }}</el-descriptions-item>
      </el-descriptions>
      
      <el-divider content-position="left">报修图片</el-divider>
      <el-row :gutter="20" v-if="repairData?.imageUrls?.length > 0">
        <el-col :span="6" v-for="(url, index) in repairData.imageUrls" :key="index">
          <el-image
            :src="url"
            :preview-src-list="repairData.imageUrls"
            fit="cover"
            style="width: 100%; height: 150px; border-radius: 8px;"
          ></el-image>
        </el-col>
      </el-row>
      <el-empty v-else description="暂无图片" :image-size="60"></el-empty>
    </el-card>
    
    <el-card v-if="repairData?.workOrder" class="mt-20">
      <template #header>
        <span class="card-title">工单信息</span>
      </template>
      
      <el-descriptions :column="2" border>
        <el-descriptions-item label="工单编号">{{ repairData.workOrder.id }}</el-descriptions-item>
        <el-descriptions-item label="工单状态">
          <el-tag :type="getWorkOrderStatusType(repairData.workOrder.status)">
            {{ getWorkOrderStatusText(repairData.workOrder.status) }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="分配人员">{{ repairData.workOrder.assignedTo?.realName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="分配人员电话">{{ repairData.workOrder.assignedTo?.phone || '-' }}</el-descriptions-item>
        <el-descriptions-item label="分配人">{{ repairData.workOrder.assignedBy?.realName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="分配时间">{{ formatDate(repairData.workOrder.assignedAt) }}</el-descriptions-item>
        <el-descriptions-item label="完成时间" v-if="repairData.workOrder.completedAt">
          {{ formatDate(repairData.workOrder.completedAt) }}
        </el-descriptions-item>
      </el-descriptions>
      
      <el-divider content-position="left">进度记录</el-divider>
      <el-timeline v-if="repairData.workOrder.progressList?.length > 0">
        <el-timeline-item
          v-for="progress in repairData.workOrder.progressList"
          :key="progress.id"
          :timestamp="formatDate(progress.createdAt)"
          placement="top"
          :type="getProgressType(progress.status)"
        >
          <el-card>
            <h4>{{ getWorkOrderStatusText(progress.status) }}</h4>
            <p>{{ progress.description }}</p>
            <p style="color: #909399; font-size: 12px;">操作人：{{ progress.createdByName }}</p>
          </el-card>
        </el-timeline-item>
      </el-timeline>
      <el-empty v-else description="暂无进度记录" :image-size="60"></el-empty>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { getRepairOrderDetail } from '../api/repair'

const route = useRoute()

const loading = ref(false)
const repairData = ref(null)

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

const workOrderStatusMap = {
  ASSIGNED: { text: '已分配', type: 'primary' },
  IN_PROGRESS: { text: '处理中', type: 'warning' },
  COMPLETED: { text: '已完成', type: 'success' }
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

function getWorkOrderStatusText(status) {
  return workOrderStatusMap[status]?.text || status
}

function getWorkOrderStatusType(status) {
  return workOrderStatusMap[status]?.type || 'info'
}

function getProgressType(status) {
  return workOrderStatusMap[status]?.type || 'info'
}

function formatDate(dateStr) {
  if (!dateStr) return '-'
  const date = new Date(dateStr)
  return date.toLocaleString('zh-CN')
}

async function fetchData() {
  const id = route.params.id
  if (!id) return

  loading.value = true
  try {
    const response = await getRepairOrderDetail(id)
    repairData.value = response.data
  } catch (error) {
    console.error('获取报修详情失败:', error)
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  fetchData()
})
</script>

<style scoped>
.repair-detail {
  padding: 0;
}

.mt-20 {
  margin-top: 20px;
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
</style>
