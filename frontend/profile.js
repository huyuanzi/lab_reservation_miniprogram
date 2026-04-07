const { get, post, clearToken } = require('../../utils/request');

Page({
  data: {
    userInfo: null,
    showPwdModal: false,
    oldPassword: '',
    newPassword: '',
    confirmNewPassword: '',
    loading: false,
    roleText: ['普通用户', '实验室管理员', '超级管理员'],
    unreadCount: 0
  },

  onLoad() {
    this.loadProfile();
    this.loadUnreadCount();
  },

  onShow() {
    this.loadProfile();
    this.loadUnreadCount();
  },

  async loadProfile() {
    try {
      const data = await get('/auth/profile');
      this.setData({ userInfo: data });
      wx.getStorageSync && wx.setStorageSync('userRole', data.role);
      const app = getApp();
      if (app && app.globalData) {
        app.globalData.userRole = data.role;
        app.globalData.userId = data.id;
      }
    } catch (e) {
      wx.showToast({ title: '获取信息失败', icon: 'none' });
    }
  },

  onShowPwdModal() {
    this.setData({ showPwdModal: true, oldPassword: '', newPassword: '', confirmNewPassword: '' });
  },

  onClosePwdModal() {
    this.setData({ showPwdModal: false });
  },

  onOldPwdInput(e) { this.setData({ oldPassword: e.detail.value }); },
  onNewPwdInput(e) { this.setData({ newPassword: e.detail.value }); },
  onConfirmNewPwdInput(e) { this.setData({ confirmNewPassword: e.detail.value }); },

  async onChangePassword() {
    const { oldPassword, newPassword, confirmNewPassword } = this.data;
    if (!oldPassword) { wx.showToast({ title: '请输入旧密码', icon: 'none' }); return; }
    if (!newPassword || newPassword.length < 6) { wx.showToast({ title: '新密码至少6位', icon: 'none' }); return; }
    if (newPassword !== confirmNewPassword) { wx.showToast({ title: '两次密码不一致', icon: 'none' }); return; }

    this.setData({ loading: true });
    try {
      await post('/auth/change-password', { oldPassword, newPassword });
      wx.showToast({ title: '修改成功', icon: 'success' });
      this.setData({ showPwdModal: false });
    } catch (e) {
      // error handled in request.js
    } finally {
      this.setData({ loading: false });
    }
  },

  onGoScan() {
    wx.navigateTo({ url: '/pages/scan/scan' });
  },

  onGoMyBooking() {
    wx.switchTab({ url: '/pages/myBooking/myBooking' });
  },

  onGoMyMessage() {
    wx.navigateTo({ url: '/pages/myMessage/myMessage' });
  },

  onGoPublicMessage() {
    wx.navigateTo({ url: '/pages/publicMessage/publicMessage' });
  },

  async loadUnreadCount() {
    try {
      const data = await get('/reminder/unread-count');
      this.setData({ unreadCount: data.count || 0 });
    } catch (e) {
      // 静默失败
    }
  },

  onGoReminder() {
    wx.navigateTo({ url: '/pages/myReminder/myReminder' });
  },

  // 进入管理后台
  onGoAdmin() {
    wx.redirectTo({ url: '/pages/adminIndex/adminIndex' });
  },

  async onLogout() {
    wx.showModal({
      title: '确认退出',
      content: '确定要退出登录吗？',
      success: async (res) => {
        if (res.confirm) {
          try {
            await post('/auth/logout', {});
          } catch (e) { /* ignore */ }
          // 清除本地存储的 Token 和用户信息
          clearToken();
          wx.clearStorageSync();
          wx.reLaunch({ url: '/pages/login/login' });
        }
      }
    });
  }
});
