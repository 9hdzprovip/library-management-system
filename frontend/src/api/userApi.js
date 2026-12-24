import axiosClient from './axiosClient';

export const getMe = () => axiosClient.get('/users/me');
export const getAll = () => axiosClient.get('/users');
export const getById = (id) => axiosClient.get(`/users/${id}`);
export const create = (data) => axiosClient.post('/users', data);
export const update = (id, data) => axiosClient.put(`/users/${id}`, data);
export const remove = (id) => axiosClient.delete(`/users/${id}`);

const userApi = { getMe, getAll, getById, create, update, delete: remove };
export default userApi;
