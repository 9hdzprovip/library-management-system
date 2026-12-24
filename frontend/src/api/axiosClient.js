import axios from 'axios';
import { clearSession, getSession, saveSession } from '../utils/session';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080';

const axiosClient = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
});

let refreshPromise = null;

async function attemptTokenRefresh() {
  const { refreshToken } = getSession();
  if (!refreshToken) {
    throw new Error('NO_REFRESH_TOKEN');
  }

  if (!refreshPromise) {
    refreshPromise = axios
      .post(`${API_BASE_URL}/auth/refresh`, { refreshToken })
      .then((res) => {
        saveSession(res.data);
        return res.data.accessToken || res.data.token;
      })
      .finally(() => {
        refreshPromise = null;
      });
  }

  return refreshPromise;
}

axiosClient.interceptors.request.use((config) => {
  const isPublicAuth =
    config.url?.startsWith('/auth/login') ||
    config.url?.startsWith('/auth/register') ||
    config.url?.startsWith('/auth/refresh');

  if (isPublicAuth) {
    return config;
  }

  const { token } = getSession();
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }

  return config;
});

axiosClient.interceptors.response.use(
  (response) => response.data,
  async (error) => {
    const originalRequest = error.config;

    if (!error.response) {
      return Promise.reject({
        status: 0,
        message: 'Không kết nối được backend. Vui lòng kiểm tra server hoặc Docker Compose.',
      });
    }

    const status = error.response.status;

    if (
      status === 401 &&
      originalRequest &&
      !originalRequest._retry &&
      !originalRequest.url?.startsWith('/auth/')
    ) {
      originalRequest._retry = true;
      try {
        const nextAccessToken = await attemptTokenRefresh();
        originalRequest.headers.Authorization = `Bearer ${nextAccessToken}`;
        return axiosClient(originalRequest);
      } catch {
        clearSession();
        if (window.location.pathname !== '/login') {
          window.location.assign('/login');
        }
      }
    }

    const backendMessage = error.response?.data?.message;
    const defaultMessages = {
      400: 'Dữ liệu gửi lên không hợp lệ.',
      401: 'Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại.',
      403: 'Bạn không có quyền thực hiện thao tác này.',
      404: 'Không tìm thấy dữ liệu.',
      409: 'Xung đột trạng thái hoặc dữ liệu đang được xử lý.',
      500: 'Máy chủ đang gặp lỗi. Vui lòng thử lại sau.',
    };

    return Promise.reject({
      status,
      message: backendMessage || defaultMessages[status] || 'Có lỗi xảy ra. Vui lòng thử lại.',
      fieldErrors: error.response?.data?.fieldErrors || null,
    });
  },
);

export default axiosClient;
