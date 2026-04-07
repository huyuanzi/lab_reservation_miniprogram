/**
 * 统一请求工具 - 对接接口文档
 * Base URL: http://localhost:8080
 * 统一响应格式: { code: 200, msg: 'success', data: {} }
 * 
 * 使用 JWT Token 认证（适合微信小程序）
 */

const BASE_URL = 'http://localhost:8080';

/**
 * 保存 Token
 */
const saveToken = (token) => {
  if (token) {
    wx.setStorageSync('token', token);
    console.log('Token 已保存');
  }
};

/**
 * 获取 Token
 */
const getToken = () => {
  return wx.getStorageSync('token') || '';
};

/**
 * 清除 Token（登出时调用）
 */
const clearToken = () => {
  wx.removeStorageSync('token');
};

/**
 * 统一 wx.request 封装
 * @param {object} options
 * @param {string} options.url - 接口路径，自动拼接 BASE_URL
 * @param {string} [options.method='GET'] - 请求方式
 * @param {object} [options.data] - 请求参数
 * @param {boolean} [options.showLoading=false] - 是否显示加载中
 * @param {boolean} [options.showError=true] - 是否自动显示错误提示
 * @returns {Promise}
 */
const request = (options) => {
  const {
    url,
    method = 'GET',
    data = {},
    showLoading = false,
    showError = true
  } = options;

  if (showLoading) {
    wx.showLoading({ title: '加载中...', mask: true });
  }

  // 获取保存的 Token
  const token = getToken();

  return new Promise((resolve, reject) => {
    wx.request({
      url: BASE_URL + url,
      method,
      data,
      header: {
        'Content-Type': 'application/json',
        // 携带 JWT Token
        'Authorization': token ? `Bearer ${token}` : ''
      },
      success: (res) => {
        if (showLoading) wx.hideLoading();

        const { code, msg, data: resData } = res.data;

        if (code === 200) {
          resolve(resData);
        } else if (code === 401) {
          // 未登录或 Token 过期，清除本地 Token
          clearToken();
          wx.showToast({ title: '请先登录', icon: 'none' });
          setTimeout(() => {
            wx.reLaunch({ url: '/pages/login/login' });
          }, 1500);
          reject(new Error('未登录'));
        } else {
          if (showError) {
            wx.showToast({ title: msg || '请求失败', icon: 'none' });
          }
          reject(new Error(msg || '请求失败'));
        }
      },
      fail: (err) => {
        if (showLoading) wx.hideLoading();
        if (showError) {
          wx.showToast({ title: '网络请求失败', icon: 'none' });
        }
        console.error('请求失败:', url, err);
        reject(err);
      }
    });
  });
};

/**
 * GET 请求
 */
const get = (url, data = {}, options = {}) => {
  return request({ url, method: 'GET', data, ...options });
};

/**
 * POST 请求
 */
const post = (url, data = {}, options = {}) => {
  return request({ url, method: 'POST', data, ...options });
};

module.exports = {
  BASE_URL,
  request,
  get,
  post,
  saveToken,
  clearToken,
  getToken
};
