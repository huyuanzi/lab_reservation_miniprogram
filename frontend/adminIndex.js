const { get } = require('../../utils/request');

Page({
  data: {
    role: 0,
    roleText: '',
    stats: {
      totalLabs: 0,
      totalUsers: 0,
      pendingReservations: 0,
      todayReservations: 0
    },
    loading: true,
    menuList: []
  },

  onLoad() {
    this.checkRole();
    this.initRole();
    this.loadStats();
  },

  /** 校验管理员权限 */
  checkRole() {
    const role = wx.getStorageSync('userRole') || 0;
    if (role < 1) {
      wx.showToast({ title: '无权限访问', icon: 'none' });
      setTimeout(() => wx.navigateBack(), 1500);
    }
  },

  onShow() {
    this.initRole();
  },

  initRole() {
    const role = wx.getStorageSync('userRole') || 0;
    const roleTexts = ['普通用户', '实验室管理员', '超级管理员'];
    this.setData({ 
      role, 
      roleText: roleTexts[role] || '未知角色'
    });
    
    // 根据角色生成菜单
    this.generateMenu(role);
  },

  generateMenu(role) {
    // 超级管理员(role=2)拥有所有权限
    // 实验室管理员(role=1)只有部分权限
    const allMenus = [
      { id: 'lab', icon: '🏫', title: '实验室管理', desc: '添加、修改、删除实验室信息', path: '/pages/adminLab/adminLab', roles: [1, 2] },
      { id: 'user', icon: '👥', title: '用户管理', desc: '查看用户、禁用/启用账号', path: '/pages/adminUser/adminUser', roles: [2] },
      { id: 'reservation', icon: '📋', title: '预约审核', desc: '审核用户提交的预约申请', path: '/pages/adminReservation/adminReservation', roles: [1, 2] },
      { id: 'abnormal', icon: '⚠️', title: '异常预约审核', desc: '审核违反规则的异常预约', path: '/pages/adminAbnormalReservation/adminAbnormalReservation', roles: [1, 2] },
      { id: 'auditRule', icon: '⚙️', title: '审核规则配置', desc: '配置智能审核规则', path: '/pages/adminAuditRule/adminAuditRule', roles: [1, 2] },
      { id: 'message', icon: '💬', title: '留言管理', desc: '查看和回复用户留言', path: '/pages/adminMessage/adminMessage', roles: [1, 2] },
      { id: 'feedback', icon: '⭐', title: '评价管理', desc: '查看用户提交的实验室评价', path: '/pages/adminFeedback/adminFeedback', roles: [1, 2] },
      { id: 'announcement', icon: '📢', title: '公告管理', desc: '发布实验室通知或规定', path: '/pages/adminAnnouncement/adminAnnouncement', roles: [1, 2] },
      { id: 'statistics', icon: '📊', title: '数据统计', desc: '实验室使用情况统计分析', path: '/pages/adminStatistics/adminStatistics', roles: [1, 2] }
    ];
    
    const menuList = allMenus.filter(menu => menu.roles.includes(role));
    this.setData({ menuList });
  },

  async loadStats() {
    try {
      // 并行请求统计数据
      const [labs, users, reservations] = await Promise.all([
        get('/lab/list').catch(() => []),
        get('/admin/user/list').catch(() => []),
        get('/admin/reservation/list').catch(() => [])
      ]);

      const pendingReservations = (reservations || []).filter(r => r.status === 0).length;
      const today = new Date().toISOString().split('T')[0];
      const todayReservations = (reservations || []).filter(r => {
        const reservationDate = new Date(r.startTime).toISOString().split('T')[0];
        return reservationDate === today;
      }).length;

      this.setData({
        stats: {
          totalLabs: (labs || []).length,
          totalUsers: (users || []).length,
          pendingReservations,
          todayReservations
        },
        loading: false
      });
    } catch (e) {
      console.error('加载统计失败:', e);
      this.setData({ loading: false });
    }
  },

  onMenuTap(e) {
    const { path } = e.currentTarget.dataset;
    wx.navigateTo({ url: path });
  },

  onRefresh() {
    this.loadStats();
  },

  onLogout() {
    wx.showModal({
      title: '退出登录',
      content: '确定要退出登录吗？',
      confirmText: '退出',
      confirmColor: '#ff4d4f',
      success: (res) => {
        if (res.confirm) {
          // 清除本地存储的登录信息
          wx.removeStorageSync('token');
          wx.removeStorageSync('userRole');
          wx.removeStorageSync('userInfo');
          wx.showToast({
            title: '已退出登录',
            icon: 'success',
            duration: 1500
          });
          setTimeout(() => {
            wx.reLaunch({ url: '/pages/login/login' });
          }, 1500);
        }
      }
    });
  }
});
