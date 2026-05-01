<template>
  <el-container>
    <el-aside width="220px">
      <div class="logo">
        <el-icon :size="28"><OfficeBuilding /></el-icon>
        <span>物业管理系统</span>
      </div>
      <el-menu
        :default-active="activeMenu"
        class="menu"
        background-color="#304156"
        text-color="#bfcbd9"
        active-text-color="#409EFF"
        router
      >
        <el-menu-item index="/dashboard">
          <el-icon><HomeFilled /></el-icon>
          <span>首页</span>
        </el-menu-item>
        
        <template v-if="userRole === 'OWNER'">
          <el-sub-menu index="repair">
            <template #title>
              <el-icon><Tools /></el-icon>
              <span>报修管理</span>
            </template>
            <el-menu-item index="/repair">我的报修</el-menu-item>
            <el-menu-item index="/repair/create">提交报修</el-menu-item>
          </el-sub-menu>
          
          <el-sub-menu index="payment">
            <template #title>
              <el-icon><Wallet /></el-icon>
              <span>缴费管理</span>
            </template>
            <el-menu-item index="/payment/pending">待缴费</el-menu-item>
            <el-menu-item index="/payment">账单管理</el-menu-item>
            <el-menu-item index="/payment/history">缴费历史</el-menu-item>
          </el-sub-menu>
        </template>
        
        <template v-if="userRole === 'STAFF' || userRole === 'ADMIN'">
          <el-sub-menu index="work-order">
            <template #title>
              <el-icon><Document /></el-icon>
              <span>工单管理</span>
            </template>
            <el-menu-item index="/work-order/pending">待分配报修</el-menu-item>
            <el-menu-item index="/work-order">所有工单</el-menu-item>
          </el-sub-menu>
          
          <el-menu-item index="/my-work-order" v-if="userRole === 'STAFF'">
            <el-icon><List /></el-icon>
            <span>我的工单</span>
          </el-menu-item>
          
          <el-sub-menu index="admin">
            <template #title>
              <el-icon><Setting /></el-icon>
              <span>管理员</span>
            </template>
            <el-menu-item index="/admin/bills">账单管理</el-menu-item>
            <el-menu-item index="/admin/bill/create">创建账单</el-menu-item>
          </el-sub-menu>
        </template>
      </el-menu>
    </el-aside>
    
    <el-container>
      <el-header>
        <div class="breadcrumb">
          <el-breadcrumb separator="/">
            <el-breadcrumb-item :to="{ path: '/dashboard' }">首页</el-breadcrumb-item>
            <el-breadcrumb-item v-if="currentTitle !== '首页'">{{ currentTitle }}</el-breadcrumb-item>
          </el-breadcrumb>
        </div>
        <div class="header-right">
          <el-badge :value="wsStore.unreadCount" :hidden="!wsStore.hasUnread" class="notification-badge">
            <el-button type="text" @click="showNotifications">
              <el-icon :size="20"><Bell /></el-icon>
            </el-button>
          </el-badge>
          
          <el-divider direction="vertical" />
          
          <div class="user-info">
            <el-dropdown @command="handleCommand">
              <span class="user-dropdown">
                <el-avatar :size="32" :src="avatarUrl">
                  <el-icon><User /></el-icon>
                </el-avatar>
                <span class="username">{{ realName }}</span>
                <el-icon><ArrowDown /></el-icon>
              </span>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="profile">个人信息</el-dropdown-item>
                  <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
        </div>
      </el-header>
      
      <el-main>
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed, watch, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '../stores/user'
import { useWebSocketStore } from '../stores/websocket'
import { ElMessageBox, ElDrawer } from 'element-plus'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const wsStore = useWebSocketStore()

const userRole = computed(() => userStore.role)
const realName = computed(() => userStore.realName)
const avatarUrl = computed(() => '')

const activeMenu = computed(() => route.path)

const currentTitle = computed(() => {
  const matchedRoute = route.matched[route.matched.length - 1]
  return matchedRoute.meta?.title || '首页'
})

function showNotifications() {
  ElDrawer({
    title: '消息通知',
    width: 400,
    direction: 'rtl',
    content: () => h('div', { style: 'padding: 20px' }, [
      h('h3', '工单消息'),
      ...wsStore.workOrderMessages.map(msg => h('div', { 
        key: msg.id, 
        style: `padding: 10px; margin: 10px 0; border-left: 4px solid ${msg.read ? '#909399' : '#409EFF'}; background: #f5f7fa; border-radius: 4px;` 
      }, [
        h('p', { style: 'margin: 0; font-weight: bold;' }, msg.content),
        h('p', { style: 'margin: 5px 0 0; color: #909399; font-size: 12px;' }, msg.timestamp)
      ])),
      h('h3', { style: 'margin-top: 20px;' }, '支付消息'),
      ...wsStore.paymentMessages.map(msg => h('div', { 
        key: msg.id, 
        style: `padding: 10px; margin: 10px 0; border-left: 4px solid ${msg.read ? '#909399' : '#67C23A'}; background: #f5f7fa; border-radius: 4px;` 
      }, [
        h('p', { style: 'margin: 0; font-weight: bold;' }, msg.content),
        h('p', { style: 'margin: 5px 0 0; color: #909399; font-size: 12px;' }, msg.timestamp)
      ]))
    ]),
    onClose: () => {
      wsStore.markAllAsRead()
    }
  })
}

import { h } from 'vue'

function handleCommand(command) {
  if (command === 'logout') {
    ElMessageBox.confirm('确定要退出登录吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    }).then(() => {
      wsStore.disconnectWebSocket()
      userStore.logoutAction()
      router.push('/login')
    }).catch(() => {})
  }
}

watch(
  () => userStore.isAuthenticated,
  (isAuthenticated) => {
    if (isAuthenticated) {
      console.log('用户已登录，连接WebSocket...')
      wsStore.connectWebSocket()
    } else {
      console.log('用户未登录，断开WebSocket...')
      wsStore.disconnectWebSocket()
    }
  },
  { immediate: true }
)

onMounted(() => {
  if (userStore.isAuthenticated) {
    wsStore.connectWebSocket()
  }
})

onUnmounted(() => {
  wsStore.disconnectWebSocket()
})
</script>

<style scoped>
.el-container {
  height: 100vh;
}

.el-aside {
  background-color: #304156;
}

.logo {
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 18px;
  font-weight: bold;
  border-bottom: 1px solid #3a4a5b;
}

.logo span {
  margin-left: 10px;
}

.menu {
  border-right: none;
}

.el-header {
  background-color: #fff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
  box-shadow: 0 1px 4px rgba(0, 21, 41, 0.08);
}

.breadcrumb {
  flex: 1;
}

.header-right {
  display: flex;
  align-items: center;
}

.notification-badge {
  cursor: pointer;
}

.user-info {
  display: flex;
  align-items: center;
}

.user-dropdown {
  display: flex;
  align-items: center;
  cursor: pointer;
  color: #606266;
}

.username {
  margin: 0 8px;
}

.el-main {
  background-color: #f0f2f5;
  padding: 20px;
}
</style>
