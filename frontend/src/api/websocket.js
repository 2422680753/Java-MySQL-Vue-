import { Client } from '@stomp/stompjs'
import SockJS from 'sockjs-client'
import { ElMessage } from 'element-plus'

let stompClient = null
let reconnectAttempts = 0
const maxReconnectAttempts = 10

const WebSocketMessageType = {
  REPAIR_STATUS_UPDATE: 'REPAIR_STATUS_UPDATE',
  WORK_ORDER_ASSIGNED: 'WORK_ORDER_ASSIGNED',
  WORK_ORDER_PROGRESS: 'WORK_ORDER_PROGRESS',
  PAYMENT_COMPLETED: 'PAYMENT_COMPLETED',
  NOTIFICATION: 'NOTIFICATION'
}

const messageHandlers = new Map()

function addMessageHandler(type, handler) {
  if (!messageHandlers.has(type)) {
    messageHandlers.set(type, [])
  }
  messageHandlers.get(type).push(handler)
}

function removeMessageHandler(type, handler) {
  if (messageHandlers.has(type)) {
    const handlers = messageHandlers.get(type)
    const index = handlers.indexOf(handler)
    if (index > -1) {
      handlers.splice(index, 1)
    }
  }
}

function handleMessage(message) {
  const type = message.type
  if (messageHandlers.has(type)) {
    const handlers = messageHandlers.get(type)
    handlers.forEach(handler => {
      try {
        handler(message)
      } catch (e) {
        console.error('消息处理失败:', e)
      }
    })
  }
}

function connect(userId, onConnected, onError) {
  if (stompClient && stompClient.connected) {
    console.log('WebSocket已连接')
    if (onConnected) onConnected()
    return
  }

  try {
    const socket = new SockJS('/ws')
    stompClient = new Client({
      webSocketFactory: () => socket,
      reconnectDelay: 5000,
      heartbeatIncoming: 10000,
      heartbeatOutgoing: 10000,
      onConnect: (frame) => {
        console.log('WebSocket连接成功', frame)
        reconnectAttempts = 0
        
        stompClient.subscribe('/user/queue/work-order', (message) => {
          const body = JSON.parse(message.body)
          console.log('收到工单消息:', body)
          handleMessage(body)
          ElMessage.info(body.message || '您有新的工单消息')
        })
        
        stompClient.subscribe('/user/queue/payment', (message) => {
          const body = JSON.parse(message.body)
          console.log('收到支付消息:', body)
          handleMessage(body)
          ElMessage.success(body.message || '支付成功')
        })
        
        stompClient.subscribe('/user/queue/notification', (message) => {
          const body = JSON.parse(message.body)
          console.log('收到通知:', body)
          handleMessage(body)
          ElMessage.info(body.message || '您有新的通知')
        })
        
        if (onConnected) onConnected()
      },
      onDisconnect: (frame) => {
        console.log('WebSocket连接断开', frame)
      },
      onStompError: (frame) => {
        console.error('STOMP错误:', frame)
        if (onError) onError(frame)
      },
      onWebSocketError: (event) => {
        console.error('WebSocket错误:', event)
        reconnectAttempts++
        if (reconnectAttempts >= maxReconnectAttempts) {
          console.error('重连次数已达上限，停止重连')
        }
      }
    })
    
    stompClient.activate()
  } catch (error) {
    console.error('WebSocket连接失败:', error)
    if (onError) onError(error)
  }
}

function disconnect() {
  if (stompClient) {
    stompClient.deactivate()
    stompClient = null
    console.log('WebSocket已断开连接')
  }
}

function subscribe(topic, callback) {
  if (stompClient && stompClient.connected) {
    return stompClient.subscribe(topic, (message) => {
      try {
        const body = JSON.parse(message.body)
        callback(body)
      } catch (e) {
        console.error('消息解析失败:', e)
      }
    })
  }
  return null
}

function isConnected() {
  return stompClient && stompClient.connected
}

export default {
  connect,
  disconnect,
  subscribe,
  isConnected,
  addMessageHandler,
  removeMessageHandler,
  WebSocketMessageType
}
