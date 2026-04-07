const { get, post, saveToken } = require('../../utils/request');

Page({
  data: {
    username: '',
    password: '',
    captcha: '',
    captchaUrl: '',
    captchaKey: '',
    loading: false
  },

  onLoad(options) {
    this.refreshCaptcha();
  },

  onShow() {
    this.refreshCaptcha();
  },

  onUsernameInput(e) {
    this.setData({ username: e.detail.value });
  },

  onPasswordInput(e) {
    this.setData({ password: e.detail.value });
  },

  onCaptchaInput(e) {
    this.setData({ captcha: e.detail.value });
  },

  refreshCaptcha() {
    this.setData({ captcha: '' });
    get('/auth/captcha', {}, { showError: false })
      .then(data => {
        this.setData({
          captchaKey: data.captchaKey,
          captchaUrl: data.captchaImage
        });
      })
      .catch((err) => {
        console.error("获取验证码失败:", err);
        this.generateLocalCaptcha();
      });
  },

  generateLocalCaptcha() {
    const chars = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
    let code = '';
    for (let i = 0; i < 4; i++) {
      code += chars.charAt(Math.floor(Math.random() * chars.length));
    }
    this.setData({ captchaUrl: '', captchaKey: 'local_' + code, captcha: '' });
    this._localCaptcha = code;
  },

  validateForm() {
    const { username, password, captcha } = this.data;
    if (!username.trim()) {
      wx.showToast({ title: '请输入用户名', icon: 'none' });
      return false;
    }
    if (!password.trim()) {
      wx.showToast({ title: '请输入密码', icon: 'none' });
      return false;
    }
    if (!captcha.trim()) {
      wx.showToast({ title: '请输入验证码', icon: 'none' });
      return false;
    }
    return true;
  },

  onLogin() {
    if (!this.validateForm()) return;

    this.setData({ loading: true });
    const { username, password, captcha, captchaKey } = this.data;

    post('/auth/login', {
      username: username.trim(),
      password: password,
      captchaKey: captchaKey,
      captchaCode: captcha.trim()
    })
      .then(data => {
        this.setData({ loading: false });
        
        // 保存 Token
        saveToken(data.token);
        
        // 保存用户信息
        wx.setStorageSync('userId', data.userId);
        wx.setStorageSync('userRole', data.role);
        
        const app = getApp();
        app.globalData.userId = data.userId;
        app.globalData.userRole = data.role;

        // 获取用户详细信息
        return get('/auth/profile');
      })
      .then(userInfo => {
        wx.setStorageSync('userInfo', userInfo);
        const app = getApp();
        app.globalData.userInfo = userInfo;

        wx.showToast({
          title: '登录成功', icon: 'success', duration: 1500
        });

        // 根据角色跳转到不同页面
        const role = userInfo.role || 0;
        setTimeout(() => {
          if (role >= 1) {
            // 管理员跳转到管理后台
            wx.redirectTo({ url: '/pages/adminIndex/adminIndex' });
          } else {
            // 普通用户跳转到首页（带 tabBar）
            wx.switchTab({ url: '/pages/labList/labList' });
          }
        }, 1500);
      })
      .catch((err) => {
        console.error("登录失败:", err);
        this.setData({ loading: false });
        this.refreshCaptcha();
      });
  },

  onForgotPassword() {
    wx.showToast({ title: '请联系管理员重置密码', icon: 'none' });
  },

  onRegister() {
    wx.navigateTo({ url: '/pages/register/register' });
  }
});
