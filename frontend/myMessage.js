const { get, post } = require('../../utils/request');

Page({
  data: {
    list: [],
    loading: false,
    refreshing: false
  },

  onLoad() {
    this.loadMyMessages();
  },

  onShow() {
    this.loadMyMessages();
  },

  async loadMyMessages() {
    this.setData({ loading: true });
    try {
      const data = await get('/message/my');
      this.setData({ list: data || [] });
    } catch (e) {
      wx.showToast({ title: '加载失败', icon: 'none' });
    } finally {
      this.setData({ loading: false, refreshing: false });
    }
  },

  async onRefresh() {
    this.setData({ refreshing: true });
    await this.loadMyMessages();
  },

  onDelete(e) {
    const { id, index } = e.currentTarget.dataset;
    wx.showModal({
      title: '确认删除',
      content: '确定要删除该留言吗？',
      success: async (res) => {
        if (res.confirm) {
          try {
            await post(`/message/delete/${id}`, {});
            const list = this.data.list.filter((_, i) => i !== index);
            this.setData({ list });
            wx.showToast({ title: '删除成功', icon: 'success' });
          } catch (e) {
            // handled in request.js
          }
        }
      }
    });
  }
});
