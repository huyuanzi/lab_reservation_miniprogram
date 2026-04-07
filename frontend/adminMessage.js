const { get, post } = require('../../utils/request');

Page({
  data: {
    list: [],
    loading: true,
    refreshing: false,
    role: 0,
    showReplyModal: false,
    replyContent: '',
    currentMessageId: null
  },

  onLoad() {
    const role = wx.getStorageSync('userRole') || 0;
    this.setData({ role });
    this.loadData();
  },

  onShow() {
    this.loadData();
  },

  async loadData() {
    this.setData({ loading: true });
    try {
      const data = await get('/admin/message/list');
      this.setData({ 
        list: data || [],
        loading: false,
        refreshing: false
      });
    } catch (e) {
      this.setData({ loading: false, refreshing: false });
    }
  },

  onRefresh() {
    this.setData({ refreshing: true });
    this.loadData();
  },

  formatTime(time) {
    if (!time) return '-';
    return time.replace('T', ' ').substring(0, 16);
  },

  /**
   * 打开回复弹窗
   */
  onReply(e) {
    const id = e.currentTarget.dataset.id;
    this.setData({ 
      showReplyModal: true,
      currentMessageId: id,
      replyContent: ''
    });
  },

  /**
   * 关闭回复弹窗
   */
  onCloseReplyModal() {
    this.setData({ 
      showReplyModal: false,
      currentMessageId: null,
      replyContent: ''
    });
  },

  onReplyInput(e) {
    this.setData({ replyContent: e.detail.value });
  },

  /**
   * 提交回复
   */
  async onSubmitReply() {
    const { currentMessageId, replyContent } = this.data;
    if (!replyContent.trim()) {
      wx.showToast({ title: '请输入回复内容', icon: 'none' });
      return;
    }

    try {
      await post(`/admin/message/reply/${currentMessageId}`, { reply: replyContent.trim() });
      wx.showToast({ title: '回复成功', icon: 'success' });
      this.onCloseReplyModal();
      this.loadData();
    } catch (e) {
      // handled in request.js
    }
  },

  /**
   * 删除留言（仅超级管理员）
   */
  onDelete(e) {
    const { role } = this.data;
    if (role !== 2) {
      wx.showToast({ title: '只有超级管理员可删除', icon: 'none' });
      return;
    }

    const id = e.currentTarget.dataset.id;
    wx.showModal({
      title: '确认删除',
      content: '确定要删除这条留言吗？删除后不可恢复。',
      confirmColor: '#ff4d4f',
      success: async (res) => {
        if (res.confirm) {
          try {
            await post(`/admin/message/delete/${id}`);
            wx.showToast({ title: '删除成功', icon: 'success' });
            this.loadData();
          } catch (e) {
            // handled in request.js
          }
        }
      }
    });
  }
});
