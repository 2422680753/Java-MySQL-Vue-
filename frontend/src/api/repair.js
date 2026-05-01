import request from './request'

export function uploadImage(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request({
    url: '/repair/upload-image',
    method: 'post',
    headers: { 'Content-Type': 'multipart/form-data' },
    data: formData
  })
}

export function uploadImages(files) {
  const formData = new FormData()
  files.forEach(file => formData.append('files', file))
  return request({
    url: '/repair/upload-images',
    method: 'post',
    headers: { 'Content-Type': 'multipart/form-data' },
    data: formData
  })
}

export function createRepairOrder(data) {
  return request({
    url: '/repair/create',
    method: 'post',
    data
  })
}

export function getMyRepairOrders() {
  return request({
    url: '/repair/my-orders',
    method: 'get'
  })
}

export function getMyWorkOrders() {
  return request({
    url: '/repair/my-work-orders',
    method: 'get'
  })
}

export function getAllRepairOrders() {
  return request({
    url: '/repair/all',
    method: 'get'
  })
}

export function getPendingRepairOrders() {
  return request({
    url: '/repair/pending',
    method: 'get'
  })
}

export function getRepairOrderDetail(id) {
  return request({
    url: `/repair/${id}`,
    method: 'get'
  })
}

export function assignWorkOrder(data) {
  return request({
    url: '/repair/assign',
    method: 'post',
    data
  })
}

export function updateWorkOrderProgress(data) {
  return request({
    url: '/repair/update-progress',
    method: 'post',
    data
  })
}

export function getAllStaff() {
  return request({
    url: '/repair/staff/list',
    method: 'get'
  })
}
