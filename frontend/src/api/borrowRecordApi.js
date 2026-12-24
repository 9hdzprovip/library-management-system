import axiosClient from './axiosClient';

export const getAll = () => axiosClient.get('/borrow-records');
export const getPaged = (params) => axiosClient.get('/borrow-records/paged', { params });
export const getMyRecords = () => axiosClient.get('/borrow-records/my');
export const getMyPaged = (params) => axiosClient.get('/borrow-records/my/paged', { params });
export const getById = (id) => axiosClient.get(`/borrow-records/${id}`);
export const getByStatus = (status) => axiosClient.get(`/borrow-records/status/${status}`);
export const requestBorrow = (data) => axiosClient.post('/borrow-records/request', data);
export const borrowBook = (data) => axiosClient.post('/borrow-records/borrow', data);
export const approve = (id, data = {}) => axiosClient.put(`/borrow-records/${id}/approve`, data);
export const reject = (id, data = {}) => axiosClient.put(`/borrow-records/${id}/reject`, data);
export const cancel = (id) => axiosClient.put(`/borrow-records/${id}/cancel`);
export const renew = (id) => axiosClient.put(`/borrow-records/${id}/renew`);
export const returnBook = (id) => axiosClient.put(`/borrow-records/${id}/return`);
export const markLost = (id, data = {}) => axiosClient.put(`/borrow-records/${id}/lost`, data);
export const updateOverdue = () => axiosClient.put('/borrow-records/update-overdue');
export const remove = (id) => axiosClient.delete(`/borrow-records/${id}`);

const borrowRecordApi = {
  getAll,
  getPaged,
  getMyRecords,
  getMyPaged,
  getById,
  getByStatus,
  requestBorrow,
  borrowBook,
  approve,
  reject,
  cancel,
  renew,
  returnBook,
  markLost,
  updateOverdue,
  delete: remove,
};

export default borrowRecordApi;
