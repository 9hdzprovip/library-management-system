import axiosClient from './axiosClient';

export const getMy = () => axiosClient.get('/reservations/my');
export const getAll = (status) =>
  axiosClient.get('/reservations', { params: status ? { status } : undefined });
export const create = (bookId) => axiosClient.post('/reservations', { bookId });
export const cancel = (id) => axiosClient.put(`/reservations/${id}/cancel`);

const reservationApi = { getMy, getAll, create, cancel };
export default reservationApi;
