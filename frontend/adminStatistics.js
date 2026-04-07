const { get } = require('../../utils/request');

Page({
  data: {
    loading: true,
    overview: {
      totalLabs: 0,
      totalUsers: 0,
      totalReservations: 0,
      todayReservations: 0
    },
    labUsage: [],
    reservationTrend: []
  },

  onLoad() {
    this.checkRole();
    this.loadData();
  },

  checkRole() {
    const role = wx.getStorageSync('userRole');
    if (role < 1) {
      wx.showToast({ title: '无权限访问', icon: 'none' });
      setTimeout(() => wx.navigateBack(), 1500);
    }
  },

  async loadData() {
    try {
      // 并行加载所有数据
      const [overview, labUsage, reservations] = await Promise.all([
        get('/statistics/overview').catch(() => ({})),
        get('/statistics/lab-usage').catch(() => ({})),
        get('/admin/reservation/list').catch(() => [])
      ]);

      // 计算今日预约
      const today = new Date().toISOString().split('T')[0];
      const todayReservations = (reservations || []).filter(r => {
        const d = new Date(r.startTime).toISOString().split('T')[0];
        return d === today;
      }).length;

      // 计算预约状态分布
      const statusCount = { pending: 0, approved: 0, rejected: 0, completed: 0 };
      (reservations || []).forEach(r => {
        if (r.status === 0) statusCount.pending++;
        else if (r.status === 1) statusCount.approved++;
        else if (r.status === 2) statusCount.rejected++;
        else if (r.status === 3) statusCount.completed++;
      });

      this.setData({
        overview: {
          totalLabs: overview.totalLabs || 0,
          totalUsers: overview.totalUsers || 0,
          totalReservations: (reservations || []).length,
          todayReservations
        },
        labUsage: labUsage.labUsageList || [],
        statusCount,
        loading: false
      });
    } catch (e) {
      console.error('加载统计失败:', e);
      this.setData({ loading: false });
    }
  },

  onRefresh() {
    this.loadData();
  }
});
