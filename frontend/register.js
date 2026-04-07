const { get, post } = require('../../utils/request');

Page({
  data: {
    username: '',
    password: '',
    confirmPassword: '',
    captchaKey: '',
    captchaImage: '',
    captchaCode: '',
    loading: false
  },

  onLoad() {
    this.loadCaptcha();
  },

  async loadCaptcha() {
    try {
      const data = await get('/auth/captcha');
      this.setData({
        captchaKey: data.captchaKey,
        captchaImage: data.captchaImage
      });
    } catch (e) {
      wx.showToast({ title: '验证码加载失败', icon: 'none' });
    }
  },

  onUsernameInput(e) {
    this.setData({ username: e.detail.value });
  },

  onPasswordInput(e) {
    this.setData({ password: e.detail.value });
  },

  onConfirmPasswordInput(e) {
    this.setData({ confirmPassword: e.detail.value });
  },

  onCaptchaInput(e) {
    this.setData({ captchaCode: e.detail.value });
  },

  onRefreshCaptcha() {
    this.loadCaptcha();
  },

  async onRegister() {
    const { username, password, confirmPassword, captchaKey, captchaCode } = this.data;

    if (!username.trim()) {
      wx.showToast({ title: '请输入用户名', icon: 'none' }); return;
    }
    if (!password.trim()) {
      wx.showToast({ title: '请输入密码', icon: 'none' }); return;
    }
    if (password.length < 6) {
      wx.showToast({ title: '密码至少6位', icon: 'none' }); return;
    }
    if (password !== confirmPassword) {
      wx.showToast({ title: '两次密码不一致', icon: 'none' }); return;
    }
    if (!captchaCode.trim()) {
      wx.showToast({ title: '请输入验证码', icon: 'none' }); return;
    }

    this.setData({ loading: true });
    try {
      await post('/auth/register', { username, password, captchaKey, captchaCode });
      wx.showToast({ title: '注册成功', icon: 'success' });
      setTimeout(() => {
        wx.navigateBack();
      }, 1500);
    } catch (e) {
      this.loadCaptcha();
      this.setData({ captchaCode: '' });
    } finally {
      this.setData({ loading: false });
    }
  },

  onGoLogin() {
    wx.navigateBack();
  }
});