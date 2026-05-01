import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { ElMessage } from 'element-plus'
import websocketService from '../api/websocket'
import { useUserStore } from './user'

export const useWebSocketStore = defineStore('websocket', () => {
  const isConnected = ref(false)
  const notifications = ref([])
  const workOrderMessages = ref([])
  const paymentMessages = ref([])

  const hasUnread = computed(() => {
    return notifications.value.some(n => !n.read) || 
           workOrderMessages.value.some(m => !m.read) ||
           paymentMessages.value.some(m => !m.read)
  })

  const unreadCount = computed(() => {
    return notifications.value.filter(n => !n.read).length +
           workOrderMessages.value.filter(m => !m.read).length +
           paymentMessages.value.filter(m => !m.read).length
  })

  function handleWorkOrderMessage(message) {
    const msg = {
      id: Date.now(),
      type: message.type,
      data: message.data,
      content: message.message,
      timestamp: message.timestamp,
      read: false
    }
    workOrderMessages.value.unshift(msg)
    
    if (workOrderMessages.value.length > 100) {
      workOrderMessages.value = workOrderMessages.value.slice(0, 100)
    }
    
    ElMessage.info({
      message: message.message,
      duration: 5000,
      showClose: true
    })
  }

  function handlePaymentMessage(message) {
    const msg = {
      id: Date.now(),
      type: message.type,
      data: message.data,
      content: message.message,
      timestamp: message.timestamp,
      read: false
    }
    paymentMessages.value.unshift(msg)
    
    if (paymentMessages.value.length > 100) {
      paymentMessages.value = paymentMessages.value.slice(0, 100)
    }
    
    ElMessage.success({
      message: message.message,
      duration: 5000,
      showClose: true
    })
  }

  function handleNotification(message) {
    const msg = {
      id: Date.now(),
      type: message.type,
      data: message.data,
      content: message.message,
      timestamp: message.timestamp,
      read: false
    }
    notifications.value.unshift(msg)
    
    if (notifications.value.length > 100) {
      notifications.value = notifications.value.slice(0, 100)
    }
  }

  function connectWebSocket() {
    const userStore = useUserStore()
    if (!userStore.isAuthenticated) {
      console.log('用户未登录，不连接WebSocket')
      return
    }

    const userId = userStore.userInfo?.id
    if (!userId) {
      console.log('用户ID为空，不连接WebSocket')
      return
    }

    websocketService.connect(
      userId,
      () => {
        isConnected.value = true
        console.log('WebSocket连接成功')
      },
      (error) => {
        isConnected.value = false
        console.error('WebSocket连接失败:', error)
      }
    )

    websocketService.addMessageHandler(
      websocketService.WebSocketMessageType.WORK_ORDER_ASSIGNED,
      handleWorkOrderMessage
    )
    websocketService.addMessageHandler(
      websocketService.WebSocketMessageType.WORK_ORDER_PROGRESS,
      handleWorkOrderMessage
    )
    websocketService.addMessageHandler(
      websocketService.WebSocketMessageType.REPAIR_STATUS_UPDATE,
      handleWorkOrderMessage
    )
    websocketService.addMessageHandler(
      websocketService.WebSocketMessageType.PAYMENT_COMPLETED,
      handlePaymentMessage
    )
    websocketService.addMessageHandler(
      websocketService.WebSocketMessageType.NOTIFICATION,
      handleNotification
    )
  }

  function disconnectWebSocket() {
    websocketService.disconnect()
    isConnected.value = false
  }

  function markAsRead(type, id) {
    let list
    if (type === 'workOrder') {
      list = workOrderMessages
    } else if (type === 'payment') {
      list = paymentMessages
    } else {
      list = notifications
    }
    
    const item = list.value.find(m => m.id === id)
    if (item) {
      item.read = true
    }
  }

  function markAllAsRead() {
    notifications.value.forEach(n => n.read = true)
    workOrderMessages.value.forEach(m => m.read = true)
    paymentMessages.value.forEach(m => m.read = true)
  }

  function clearAll() {
    notifications.value = []
    workOrderMessages.value = []
    paymentMessages.value = []
  }

  return {
    isConnected,
    notifications,
    workOrderMessages,
    paymentMessages,
    hasUnread,
    unreadCount,
    connectWebSocket,
    disconnectWebSocket,
    markAsRead,
    markAllAsRead,
    clearAll
  }
})
