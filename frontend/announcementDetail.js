const { get } = require('../../utils/request');

Page({
  data: {
    detail: null,
    loading: true
  },

  onLoad(options) {
    const { id } = options;
    if (id) {
      this.loadDetail(id);
    } else {
      wx.showToast({ title: '参数错误', icon: 'none' });
    }
  },

  async loadDetail(id) {
    this.setData({ loading: true });
    try {
      const data = await get(`/announcement/detail/${id}`);
      this.setData({ detail: data });
      wx.setNavigationBarTitle({ title: data.title || '公告详情' });
    } catch (e) {
      wx.showToast({ title: '加载失败', icon: 'none' });
    } finally {
      this.setData({ loading: false });
    }
  }
});
