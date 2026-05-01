<template>
  <div class="dashboard">
    <el-row :gutter="20">
      <el-col :span="6" v-for="item in stats" :key="item.title">
        <el-card class="stat-card" :body-style="{ padding: '20px' }">
          <div class="stat-content">
            <div class="stat-info">
              <p class="stat-title">{{ item.title }}</p>
              <p class="stat-value">{{ item.value }}</p>
              <p class="stat-desc" :class="item.trend">{{ item.desc }}</p>
            </div>
            <div class="stat-icon" :style="{ background: item.bgColor }">
              <el-icon :size="30" :color="item.iconColor">
                <component :is="item.icon" />
              </el-icon>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" class="mt-20">
      <el-col :span="12">
        <el-card>
          <template #header>
            <span class="card-title">快捷操作</span>
          </template>
          <el-row :gutter="20">
            <el-col :span="8" v-if="userRole === 'OWNER'">
              <div class="quick-action" @click="$router.push('/repair/create')">
                <el-icon :size="40" color="#409EFF"><Tools /></el-icon>
                <p>提交报修</p>
              </div>
            </el-col>
            <el-col :span="8" v-if="userRole === 'OWNER'">
              <div class="quick-action" @click="$router.push('/payment/pending')">
                <el-icon :size="40" color="#67C23A"><Wallet /></el-icon>
                <p>待缴费</p>
              </div>
            </el-col>
            <el-col :span="8" v-if="userRole === 'OWNER'">
              <div class="quick-action" @click="$router.push('/repair')">
                <el-icon :size="40" color="#E6A23C"><Document /></el-icon>
                <p>我的报修</p>
              </div>
            </el-col>
            <el-col :span="8" v-if="userRole === 'STAFF' || userRole === 'ADMIN'">
              <div class="quick-action" @click="$router.push('/work-order/pending')">
                <el-icon :size="40" color="#F56C6C"><List /></el-icon>
                <p>待分配工单</p>
              </div>
            </el-col>
            <el-col :span="8" v-if="userRole === 'STAFF' || userRole === 'ADMIN'">
              <div class="quick-action" @click="$router.push('/admin/bill/create')">
                <el-icon :size="40" color="#409EFF"><DocumentAdd /></el-icon>
                <p>创建账单</p>
              </div>
            </el-col>
            <el-col :span="8" v-if="userRole === 'STAFF'">
              <div class="quick-action" @click="$router.push('/my-work-order')">
                <el-icon :size="40" color="#67C23A"><Setting /></el-icon>
                <p>我的工单</p>
              </div>
            </el-col>
          </el-row>
        </el-card>
      </el-col>

      <el-col :span="12">
        <el-card>
          <template #header>
            <span class="card-title">用户信息</span>
          </template>
          <el-descriptions :column="2" border>
            <el-descriptions-item label="用户名">{{ userInfo?.username }}</el-descriptions-item>
            <el-descriptions-item label="角色">
              <el-tag :type="roleTagType">{{ roleText }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="真实姓名">{{ userInfo?.realName }}</el-descriptions-item>
            <el-descriptions-item label="手机号">{{ userInfo?.phone }}</el-descriptions-item>
            <el-descriptions-item label="邮箱" :span="2">{{ userInfo?.email || '-' }}</el-descriptions-item>
            <template v-if="userInfo?.ownerInfo">
              <el-descriptions-item label="房间号">{{ userInfo.ownerInfo.roomNumber }}</el-descriptions-item>
              <el-descriptions-item label="楼栋">{{ userInfo.ownerInfo.building || '-' }}</el-descriptions-item>
              <el-descriptions-item label="楼层">{{ userInfo.ownerInfo.floor || '-' }}</el-descriptions-item>
              <el-descriptions-item label="余额">
                <span style="color: #409EFF; font-weight: bold;">¥{{ userInfo.ownerInfo.balance }}</span>
              </el-descriptions-item>
            </template>
            <template v-if="userInfo?.staffInfo">
              <el-descriptions-item label="部门">{{ userInfo.staffInfo.department || '-' }}</el-descriptions-item>
              <el-descriptions-item label="职位">{{ userInfo.staffInfo.position || '-' }}</el-descriptions-item>
            </template>
          </el-descriptions>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useUserStore } from '../stores/user'

const userStore = useUserStore()

const userRole = computed(() => userStore.role)
const userInfo = computed(() => userStore.userInfo)

const roleText = computed(() => {
  const map = {
    OWNER: '业主',
    STAFF: '物业人员',
    ADMIN: '管理员'
  }
  return map[userRole.value] || '未知'
})

const roleTagType = computed(() => {
  const map = {
    OWNER: 'primary',
    STAFF: 'success',
    ADMIN: 'danger'
  }
  return map[userRole.value] || 'info'
})

const stats = computed(() => {
  if (userRole.value === 'OWNER') {
    return [
      { title: '待处理报修', value: '0', desc: '等待处理', trend: 'up', icon: 'Tools', bgColor: 'rgba(64, 158, 255, 0.1)', iconColor: '#409EFF' },
      { title: '待缴费', value: '0', desc: '未支付账单', trend: 'up', icon: 'Wallet', bgColor: 'rgba(103, 194, 58, 0.1)', iconColor: '#67C23A' },
      { title: '本月报修', value: '0', desc: '本月提交', trend: 'down', icon: 'Document', bgColor: 'rgba(230, 162, 60, 0.1)', iconColor: '#E6A23C' },
      { title: '本月缴费', value: '¥0', desc: '已支付金额', trend: 'up', icon: 'Money', bgColor: 'rgba(245, 108, 108, 0.1)', iconColor: '#F56C6C' }
    ]
  } else {
    return [
      { title: '待分配报修', value: '0', desc: '等待分配', trend: 'up', icon: 'List', bgColor: 'rgba(64, 158, 255, 0.1)', iconColor: '#409EFF' },
      { title: '处理中工单', value: '0', desc: '进行中', trend: 'down', icon: 'Setting', bgColor: 'rgba(103, 194, 58, 0.1)', iconColor: '#67C23A' },
      { title: '本月完成', value: '0', desc: '已完成工单', trend: 'up', icon: 'CircleCheck', bgColor: 'rgba(230, 162, 60, 0.1)', iconColor: '#E6A23C' },
      { title: '本月账单', value: '0', desc: '创建账单数', trend: 'up', icon: 'Document', bgColor: 'rgba(245, 108, 108, 0.1)', iconColor: '#F56C6C' }
    ]
  }
})
</script>

<style scoped>
.dashboard {
  padding: 0;
}

.mt-20 {
  margin-top: 20px;
}

.stat-card {
  border-radius: 8px;
  border: none;
}

.stat-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.stat-info {
  flex: 1;
}

.stat-title {
  font-size: 14px;
  color: #909399;
  margin: 0 0 8px 0;
}

.stat-value {
  font-size: 28px;
  font-weight: bold;
  color: #303133;
  margin: 0 0 8px 0;
}

.stat-desc {
  font-size: 12px;
  margin: 0;
}

.stat-desc.up {
  color: #67C23A;
}

.stat-desc.down {
  color: #F56C6C;
}

.stat-icon {
  width: 60px;
  height: 60px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
}

.card-title {
  font-weight: bold;
  font-size: 16px;
}

.quick-action {
  text-align: center;
  padding: 20px;
  cursor: pointer;
  border-radius: 8px;
  transition: all 0.3s;
}

.quick-action:hover {
  background-color: #f5f7fa;
}

.quick-action p {
  margin-top: 10px;
  color: #606266;
  font-size: 14px;
}
</style>
