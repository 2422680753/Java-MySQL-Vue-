import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '../stores/user'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('../views/Login.vue'),
    meta: { title: '登录' }
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('../views/Register.vue'),
    meta: { title: '注册' }
  },
  {
    path: '/',
    component: () => import('../layouts/MainLayout.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('../views/Dashboard.vue'),
        meta: { title: '首页', requiresAuth: true }
      },
      {
        path: 'repair',
        name: 'RepairList',
        component: () => import('../views/repair/RepairList.vue'),
        meta: { title: '我的报修', requiresAuth: true, roles: ['OWNER'] }
      },
      {
        path: 'repair/create',
        name: 'CreateRepair',
        component: () => import('../views/repair/CreateRepair.vue'),
        meta: { title: '提交报修', requiresAuth: true, roles: ['OWNER'] }
      },
      {
        path: 'repair/detail/:id',
        name: 'RepairDetail',
        component: () => import('../views/repair/RepairDetail.vue'),
        meta: { title: '报修详情', requiresAuth: true }
      },
      {
        path: 'work-order',
        name: 'WorkOrderList',
        component: () => import('../views/repair/WorkOrderList.vue'),
        meta: { title: '工单管理', requiresAuth: true, roles: ['STAFF', 'ADMIN'] }
      },
      {
        path: 'work-order/pending',
        name: 'PendingRepairList',
        component: () => import('../views/repair/PendingRepairList.vue'),
        meta: { title: '待分配报修', requiresAuth: true, roles: ['STAFF', 'ADMIN'] }
      },
      {
        path: 'my-work-order',
        name: 'MyWorkOrderList',
        component: () => import('../views/repair/MyWorkOrderList.vue'),
        meta: { title: '我的工单', requiresAuth: true, roles: ['STAFF'] }
      },
      {
        path: 'payment',
        name: 'PaymentList',
        component: () => import('../views/payment/PaymentList.vue'),
        meta: { title: '账单管理', requiresAuth: true, roles: ['OWNER'] }
      },
      {
        path: 'payment/pending',
        name: 'PendingPaymentList',
        component: () => import('../views/payment/PendingPaymentList.vue'),
        meta: { title: '待缴费', requiresAuth: true, roles: ['OWNER'] }
      },
      {
        path: 'payment/detail/:id',
        name: 'PaymentDetail',
        component: () => import('../views/payment/PaymentDetail.vue'),
        meta: { title: '账单详情', requiresAuth: true }
      },
      {
        path: 'payment/history',
        name: 'PaymentHistory',
        component: () => import('../views/payment/PaymentHistory.vue'),
        meta: { title: '缴费历史', requiresAuth: true, roles: ['OWNER'] }
      },
      {
        path: 'admin/bills',
        name: 'AdminBillList',
        component: () => import('../views/admin/BillList.vue'),
        meta: { title: '账单管理', requiresAuth: true, roles: ['STAFF', 'ADMIN'] }
      },
      {
        path: 'admin/bill/create',
        name: 'CreateBill',
        component: () => import('../views/admin/CreateBill.vue'),
        meta: { title: '创建账单', requiresAuth: true, roles: ['STAFF', 'ADMIN'] }
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  document.title = to.meta.title ? `${to.meta.title} - 物业管理系统` : '物业管理系统'
  
  const userStore = useUserStore()
  const isAuthenticated = userStore.isAuthenticated
  const userRole = userStore.role

  if (to.meta.requiresAuth && !isAuthenticated) {
    next('/login')
  } else if (to.meta.roles && !to.meta.roles.includes(userRole)) {
    next('/dashboard')
  } else if ((to.path === '/login' || to.path === '/register') && isAuthenticated) {
    next('/dashboard')
  } else {
    next()
  }
})

export default router
