import axiosClient from './axiosClient';

export const login = (data) => axiosClient.post('/auth/login', data);
export const register = (data) => axiosClient.post('/auth/register', data);
export const refresh = (refreshToken) => axiosClient.post('/auth/refresh', { refreshToken });
export const logout = (refreshToken) => axiosClient.post('/auth/logout', { refreshToken });

const authApi = { login, register, refresh, logout };
export default authApi;
