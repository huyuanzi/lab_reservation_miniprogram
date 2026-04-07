const { get, post } = require('../../utils/request');

Page({
  data: {
    messageList: [],
    content: '',
    loading: false,
    submitting: false,
    refreshing: false,
    userId: null
  },

  onLoad() {
    const userId = wx.getStorageSync('userId');
    this.setData({ userId });
    this.loadMessages();
  },

  onShow() {
    this.loadMessages();
  },

  async loadMessages() {
    this.setData({ loading: true });
    try {
      // 获取所有公开留言（公共留言板）
      const data = await get('/message/public', {}, { showError: false });
      this.setData({ messageList: data || [] });
    } catch (e) {
      wx.showToast({ title: '加载失败', icon: 'none' });
    } finally {
      this.setData({ loading: false, refreshing: false });
    }
  },

  async onRefresh() {
    this.setData({ refreshing: true });
    await this.loadMessages();
  },

  onContentInput(e) {
    this.setData({ content: e.detail.value });
  },

  async onSubmit() {
    const { content } = this.data;
    if (!content.trim()) {
      wx.showToast({ title: '请输入留言内容', icon: 'none' });
      return;
    }

    this.setData({ submitting: true });
    try {
      await post('/message/submit', { content: content.trim() });
      wx.showToast({ title: '留言成功', icon: 'success' });
      this.setData({ content: '' });
      await this.loadMessages();
    } catch (e) {
      // handled in request.js
    } finally {
      this.setData({ submitting: false });
    }
  },

  formatTime(time) {
    if (!time) return '';
    return time.replace('T', ' ').substring(0, 16);
  }
});
