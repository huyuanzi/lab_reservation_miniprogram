const { get, post } = require('../../utils/request');

Page({
  data: {
    userList: [],
    loading: false,
    refreshing: false,
    roleTexts: ['普通用户', '实验室管理员', '超级管理员']
  },

  onLoad() {
    this.checkRole();
    this.loadList();
  },

  checkRole() {
    const role = wx.getStorageSync('userRole');
    if (role < 2) {
      wx.showToast({ title: '仅超级管理员可访问', icon: 'none' });
      setTimeout(() => wx.navigateBack(), 1500);
    }
  },

  async loadList() {
    this.setData({ loading: true });
    try {
      const data = await get('/admin/user/list');
      this.setData({ userList: data || [] });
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

  // 切换用户状态（启用/禁用）
  onToggleStatus(e) {
    const { id, status, name } = e.currentTarget.dataset;
    const action = status === 1 ? '禁用' : '启用';
    
    wx.showModal({
      title: '确认操作',
      content: `确定${action}用户「${name}」吗？`,
      success: async (res) => {
        if (res.confirm) {
          try {
            await post(`/admin/user/toggle/${id}`, {});
            wx.showToast({ title: `${action}成功`, icon: 'success' });
            await this.loadList();
          } catch (e) {}
        }
      }
    });
  },

  // 设置用户角色
  onSetRole(e) {
    const { id, role, name } = e.currentTarget.dataset;
    const roleTexts = this.data.roleTexts;
    
    wx.showActionSheet({
      itemList: roleTexts,
      success: async (res) => {
        const newRole = res.tapIndex;
        if (newRole === role) return;
        
        try {
          await post(`/admin/user/role/${id}`, { role: newRole });
          wx.showToast({ title: '设置成功', icon: 'success' });
          await this.loadList();
        } catch (e) {}
      }
    });
  }
});
