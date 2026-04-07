const { get, post } = require('../../utils/request');

Page({
  data: {
    list: [],
    loading: false,
    refreshing: false,
    unreadCount: 0
  },

  onLoad() {
    this.loadData();
    this.loadUnreadCount();
  },

  onShow() {
    this.loadData();
    this.loadUnreadCount();
  },

  async loadData() {
    this.setData({ loading: true });
    try {
      const data = await get('/reminder/list');
      this.setData({ list: data || [] });
    } catch (e) {
      wx.showToast({ title: '加载失败', icon: 'none' });
    } finally {
      this.setData({ loading: false, refreshing: false });
    }
  },

  async loadUnreadCount() {
    try {
      const data = await get('/reminder/unread-count');
      this.setData({ unreadCount: data.count || 0 });
    } catch (e) {
      // 静默失败
    }
  },

  async onRefresh() {
    this.setData({ refreshing: true });
    await this.loadData();
    await this.loadUnreadCount();
  },

  formatTime(time) {
    if (!time) return '';
    return time.replace('T', ' ').substring(0, 16);
  },

  /**
   * 标记为已读
   */
  async onMarkRead(e) {
    const { id, index } = e.currentTarget.dataset;
    try {
      await post(`/reminder/read/${id}`);
      // 更新本地状态
      const list = this.data.list;
      if (list[index]) {
        list[index].isRead = 1;
      }
      this.setData({ list });
      await this.loadUnreadCount();
    } catch (e) {
      // 静默失败
    }
  },

  /**
   * 全部标记为已读
   */
  async onMarkAllRead() {
    wx.showModal({
      title: '确认操作',
      content: '确定要将所有通知标记为已读吗？',
      success: async (res) => {
        if (res.confirm) {
          try {
            await post('/reminder/read-all');
            wx.showToast({ title: '操作成功', icon: 'success' });
            await this.loadData();
            await this.loadUnreadCount();
          } catch (e) {
            // 静默失败
          }
        }
      }
    });
  }
});
