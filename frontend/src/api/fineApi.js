import axiosClient from './axiosClient';

export const getMy = () => axiosClient.get('/fines/my');
export const getAll = (status) =>
  axiosClient.get('/fines', { params: status ? { status } : undefined });
export const pay = (id) => axiosClient.put(`/fines/${id}/pay`);
export const waive = (id) => axiosClient.put(`/fines/${id}/waive`);

const fineApi = { getMy, getAll, pay, waive };
export default fineApi;
