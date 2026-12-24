import axiosClient from './axiosClient';

export const getRecent = () => axiosClient.get('/audit-logs');
export const getByEntity = (entityType, entityId) =>
  axiosClient.get('/audit-logs/entity', { params: { entityType, entityId } });

const auditLogApi = { getRecent, getByEntity };
export default auditLogApi;
