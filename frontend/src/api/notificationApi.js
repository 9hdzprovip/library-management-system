import axiosClient from './axiosClient';

export const create = (data) => axiosClient.post('/notifications', data);
export const getMyNotifications = () => axiosClient.get('/notifications/my');
export const getUnreadCount = () => axiosClient.get('/notifications/my/unread-count');
export const markAsRead = (id) => axiosClient.put(`/notifications/${id}/read`);
export const markAllAsRead = () => axiosClient.put('/notifications/read-all');

const notificationApi = {
  create,
  getMyNotifications,
  getUnreadCount,
  markAsRead,
  markAllAsRead,
};

export default notificationApi;
