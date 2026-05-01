<template>
  <div class="my-work-order-list">
    <el-card>
      <template #header>
        <div class="card-header">
          <span class="card-title">我的工单</span>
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
        <el-table-column label="业主电话" width="120">
          <template #default="scope">
            {{ scope.row.owner?.phone }}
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
            <el-tag :type="getWorkOrderStatusType(scope.row.workOrder?.status)">
              {{ getWorkOrderStatusText(scope.row.workOrder?.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="分配时间" width="180">
          <template #default="scope">
            {{ formatDate(scope.row.workOrder?.assignedAt) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="scope">
            <el-button type="primary" link @click="viewDetail(scope.row.id)">详情</el-button>
            <el-button 
              type="success" 
              link 
              @click="openUpdateProgressDialog(scope.row)"
              :disabled="scope.row.workOrder?.status === 'COMPLETED'"
            >
              更新进度
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      
      <el-empty v-if="!loading && workOrderList.length === 0" description="暂无工单"></el-empty>
    </el-card>

    <el-dialog v-model="updateDialogVisible" title="更新工单进度" width="500px">
      <el-form :model="progressForm" label-width="100px">
        <el-form-item label="报修单">
          <el-input :value="currentRepair?.title" disabled></el-input>
        </el-form-item>
        <el-form-item label="当前状态">
          <el-tag :type="getWorkOrderStatusType(currentRepair?.workOrder?.status)">
            {{ getWorkOrderStatusText(currentRepair?.workOrder?.status) }}
          </el-tag>
        </el-form-item>
        <el-form-item label="更新状态">
          <el-radio-group v-model="progressForm.status">
            <el-radio value="IN_PROGRESS">处理中</el-radio>
            <el-radio value="COMPLETED">已完成</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="进度描述">
          <el-input
            v-model="progressForm.description"
            type="textarea"
            :rows="4"
            placeholder="请描述进度"
          ></el-input>
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="updateDialogVisible = false">取消</el-button>
          <el-button type="primary" :loading="updateLoading" @click="handleUpdateProgress">确定</el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getMyWorkOrders, updateWorkOrderProgress } from '../api/repair'

const router = useRouter()

const loading = ref(false)
const updateLoading = ref(false)
const workOrderList = ref([])
const statusFilter = ref('')
const updateDialogVisible = ref(false)
const currentRepair = ref(null)

const progressForm = reactive({
  workOrderId: null,
  status: 'IN_PROGRESS',
  description: ''
})

const filteredList = computed(() => {
  if (!statusFilter.value) return workOrderList.value
  return workOrderList.value.filter(item => {
    return item.workOrder?.status === statusFilter.value
  })
})

const priorityMap = {
  LOW: { text: '低', type: 'info' },
  MEDIUM: { text: '中', type: 'warning' },
  HIGH: { text: '高', type: 'danger' }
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

function openUpdateProgressDialog(repair) {
  currentRepair.value = repair
  progressForm.workOrderId = repair.workOrder?.id
  progressForm.status = repair.workOrder?.status === 'ASSIGNED' ? 'IN_PROGRESS' : repair.workOrder?.status
  progressForm.description = ''
  updateDialogVisible.value = true
}

async function handleUpdateProgress() {
  if (!progressForm.description.trim()) {
    ElMessage.warning('请输入进度描述')
    return
  }

  try {
    await ElMessageBox.confirm('确认更新进度？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    return
  }

  updateLoading.value = true
  try {
    await updateWorkOrderProgress({
      workOrderId: progressForm.workOrderId,
      status: progressForm.status,
      description: progressForm.description
    })
    ElMessage.success('进度更新成功')
    updateDialogVisible.value = false
    fetchData()
  } catch (error) {
    ElMessage.error(error.message || '更新失败')
  } finally {
    updateLoading.value = false
  }
}

function filterByStatus() {
  // 过滤逻辑在 computed 中处理
}

async function fetchData() {
  loading.value = true
  try {
    const response = await getMyWorkOrders()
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
.my-work-order-list {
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
