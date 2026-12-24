import axiosClient from './axiosClient';

export const getSummary = () => axiosClient.get('/dashboard/summary');

const dashboardApi = { getSummary };
export default dashboardApi;
