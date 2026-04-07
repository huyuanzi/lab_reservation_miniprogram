const { get } = require('../../utils/request');

Page({
  data: {
    list: [],
    loading: false,
    refreshing: false
  },

  onLoad() {
    this.loadList();
  },

  onShow() {
    this.loadList();
  },

  async loadList() {
    this.setData({ loading: true });
    try {
      const data = await get('/announcement/list');
      this.setData({ list: data || [] });
    } catch (e) {
      wx.showToast({ title: '加载失败', icon: 'none' });
    } finally {
      this.setData({ loading: false, refreshing: false });
    }
  },

  async onRefresh() {
    this.setData({ refreshing: true });
    await this.loadList();
  },

  onGoDetail(e) {
    const { id } = e.currentTarget.dataset;
    wx.navigateTo({ url: `/pages/announcementDetail/announcementDetail?id=${id}` });
  }
});
