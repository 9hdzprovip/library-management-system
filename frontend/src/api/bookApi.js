import axiosClient from './axiosClient';

export const getAll = () => axiosClient.get('/books');
export const getPaged = (params) => axiosClient.get('/books/paged', { params });
export const getById = (id) => axiosClient.get(`/books/${id}`);
export const searchByTitle = (title) => axiosClient.get('/books/search', { params: { title } });
export const getByAuthor = (authorId) => axiosClient.get(`/books/author/${authorId}`);
export const getByCategory = (categoryId) => axiosClient.get(`/books/category/${categoryId}`);
export const create = (data) => axiosClient.post('/books', data);
export const update = (id, data) => axiosClient.put(`/books/${id}`, data);
export const remove = (id) => axiosClient.delete(`/books/${id}`);

const bookApi = {
  getAll,
  getPaged,
  getById,
  searchByTitle,
  getByAuthor,
  getByCategory,
  create,
  update,
  delete: remove,
};

export default bookApi;
