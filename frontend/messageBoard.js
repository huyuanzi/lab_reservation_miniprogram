const { get, post } = require('../../utils/request');

Page({
  data: {
    labId: null,
    labName: '',
    deviceId: null,
    messageList: [],
    content: '',
    loading: false,
    submitting: false,
    refreshing: false
  },

  onLoad(options) {
    const { labId, labName, deviceId } = options;
    this.setData({
      labId: labId ? Number(labId) : null,
      labName: labName ? decodeURIComponent(labName) : '',
      deviceId: deviceId ? Number(deviceId) : null
    });
    this.loadMessages();
  },

  async loadMessages() {
    const { labId } = this.data;
    this.setData({ loading: true });
    try {
      let data = [];
      if (labId) {
        data = await get(`/message/lab/${labId}`);
      }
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
    const { labId, deviceId, content } = this.data;
    if (!content.trim()) {
      wx.showToast({ title: '请输入留言内容', icon: 'none' }); return;
    }

    this.setData({ submitting: true });
    try {
      const body = { content };
      if (labId) body.labId = labId;
      if (deviceId) body.deviceId = deviceId;
      await post('/message/submit', body);
      wx.showToast({ title: '留言成功', icon: 'success' });
      this.setData({ content: '' });
      await this.loadMessages();
    } catch (e) {
      // handled in request.js
    } finally {
      this.setData({ submitting: false });
    }
  },

  onGoMyMessage() {
    wx.navigateTo({ url: '/pages/myMessage/myMessage' });
  }
});
