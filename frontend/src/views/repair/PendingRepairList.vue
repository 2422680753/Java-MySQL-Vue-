<template>
  <div class="pending-repair-list">
    <el-card>
      <template #header>
        <span class="card-title">待分配报修</span>
      </template>
      
      <el-table :data="repairList" v-loading="loading" stripe>
        <el-table-column prop="id" label="编号" width="80"></el-table-column>
        <el-table-column prop="title" label="标题" min-width="200"></el-table-column>
        <el-table-column label="业主信息" min-width="150">
          <template #default="scope">
            <div>
              <p>{{ scope.row.owner?.realName }}</p>
              <p style="color: #909399; font-size: 12px;">{{ scope.row.owner?.roomNumber }}</p>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="priority" label="优先级" width="100">
          <template #default="scope">
            <el-tag :type="getPriorityType(scope.row.priority)">
              {{ getPriorityText(scope.row.priority) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="location" label="位置" width="150"></el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="180">
          <template #default="scope">
            {{ formatDate(scope.row.createdAt) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="scope">
            <el-button type="primary" link @click="viewDetail(scope.row.id)">详情</el-button>
            <el-button type="success" link @click="openAssignDialog(scope.row)">分配</el-button>
          </template>
        </el-table-column>
      </el-table>
      
      <el-empty v-if="!loading && repairList.length === 0" description="暂无待分配的报修"></el-empty>
    </el-card>

    <el-dialog v-model="assignDialogVisible" title="分配工单" width="500px">
      <el-form :model="assignForm" label-width="100px">
        <el-form-item label="报修单">
          <el-input :value="currentRepair?.title" disabled></el-input>
        </el-form-item>
        <el-form-item label="分配给">
          <el-select v-model="assignForm.assignedToStaffId" placeholder="请选择物业人员" style="width: 100%;">
            <el-option
              v-for="staff in staffList"
              :key="staff.id"
              :label="`${staff.user?.realName} - ${staff.department || ''} - ${staff.position || ''}`"
              :value="staff.id"
            ></el-option>
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="assignDialogVisible = false">取消</el-button>
          <el-button type="primary" :loading="assignLoading" @click="handleAssign">确定分配</el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getPendingRepairOrders, getAllStaff, assignWorkOrder } from '../api/repair'

const router = useRouter()

const loading = ref(false)
const assignLoading = ref(false)
const repairList = ref([])
const staffList = ref([])
const assignDialogVisible = ref(false)
const currentRepair = ref(null)

const assignForm = reactive({
  assignedToStaffId: null
})

const priorityMap = {
  LOW: { text: '低', type: 'info' },
  MEDIUM: { text: '中', type: 'warning' },
  HIGH: { text: '高', type: 'danger' }
}

function getPriorityText(priority) {
  return priorityMap[priority]?.text || priority
}

function getPriorityType(priority) {
  return priorityMap[priority]?.type || 'info'
}

function formatDate(dateStr) {
  if (!dateStr) return '-'
  const date = new Date(dateStr)
  return date.toLocaleString('zh-CN')
}

function viewDetail(id) {
  router.push(`/repair/detail/${id}`)
}

function openAssignDialog(repair) {
  currentRepair.value = repair
  assignForm.assignedToStaffId = null
  assignDialogVisible.value = true
}

async function handleAssign() {
  if (!assignForm.assignedToStaffId) {
    ElMessage.warning('请选择分配对象')
    return
  }

  try {
    await ElMessageBox.confirm('确认分配该工单？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    return
  }

  assignLoading.value = true
  try {
    await assignWorkOrder({
      repairOrderId: currentRepair.value.id,
      assignedToStaffId: assignForm.assignedToStaffId
    })
    ElMessage.success('分配成功')
    assignDialogVisible.value = false
    fetchData()
  } catch (error) {
    ElMessage.error(error.message || '分配失败')
  } finally {
    assignLoading.value = false
  }
}

async function fetchData() {
  loading.value = true
  try {
    const [repairRes, staffRes] = await Promise.all([
      getPendingRepairOrders(),
      getAllStaff()
    ])
    repairList.value = repairRes.data || []
    staffList.value = staffRes.data || []
  } catch (error) {
    console.error('获取数据失败:', error)
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  fetchData()
})
</script>

<style scoped>
.pending-repair-list {
  padding: 0;
}

.card-title {
  font-weight: bold;
  font-size: 16px;
}
</style>
