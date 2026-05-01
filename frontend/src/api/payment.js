import request from './request'

export function getMyBills() {
  return request({
    url: '/payment/my-bills',
    method: 'get'
  })
}

export function getMyPendingBills() {
  return request({
    url: '/payment/my-pending-bills',
    method: 'get'
  })
}

export function getBillDetail(id) {
  return request({
    url: `/payment/bill/${id}`,
    method: 'get'
  })
}

export function getMyPaymentHistory() {
  return request({
    url: '/payment/my-history',
    method: 'get'
  })
}

export function payBill(data) {
  return request({
    url: '/payment/pay',
    method: 'post',
    data
  })
}

export function createBill(data) {
  return request({
    url: '/payment/create-bill',
    method: 'post',
    data
  })
}

export function getAllBills() {
  return request({
    url: '/payment/all-bills',
    method: 'get'
  })
}

export function getAllFeeTypes() {
  return request({
    url: '/payment/fee-types',
    method: 'get'
  })
}
