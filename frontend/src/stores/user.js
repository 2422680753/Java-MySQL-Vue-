import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { login, getCurrentUser, logout } from '../api/auth'

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('token') || '')
  const userInfo = ref(JSON.parse(localStorage.getItem('userInfo') || 'null'))

  const isAuthenticated = computed(() => !!token.value && !!userInfo.value)
  const role = computed(() => userInfo.value?.role || '')
  const username = computed(() => userInfo.value?.username || '')
  const realName = computed(() => userInfo.value?.realName || '')
  const ownerInfo = computed(() => userInfo.value?.ownerInfo || null)
  const staffInfo = computed(() => userInfo.value?.staffInfo || null)

  async function loginAction(loginData) {
    try {
      const response = await login(loginData)
      const data = response.data
      token.value = data.token
      localStorage.setItem('token', data.token)
      
      await fetchUserInfo()
      return response
    } catch (error) {
      throw error
    }
  }

  async function fetchUserInfo() {
    try {
      const response = await getCurrentUser()
      userInfo.value = response.data
      localStorage.setItem('userInfo', JSON.stringify(response.data))
      return response
    } catch (error) {
      throw error
    }
  }

  function logoutAction() {
    token.value = ''
    userInfo.value = null
    localStorage.removeItem('token')
    localStorage.removeItem('userInfo')
  }

  return {
    token,
    userInfo,
    isAuthenticated,
    role,
    username,
    realName,
    ownerInfo,
    staffInfo,
    loginAction,
    fetchUserInfo,
    logoutAction
  }
})
