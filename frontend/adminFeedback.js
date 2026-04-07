const { get } = require('../../utils/request');

Page({
  data: {
    list: [],
    loading: true,
    refreshing: false,
    labMap: {},
    userMap: {}
  },

  onLoad() {
    this.loadData();
  },

  onShow() {
    this.loadData();
  },

  async loadData() {
    this.setData({ loading: true });
    try {
      const [feedbacks, labs, users] = await Promise.all([
        get('/feedback/admin/all'),
        get('/lab/list', {}, { showError: false }).catch(() => []),
        get('/admin/user/list', {}, { showError: false }).catch(() => [])
      ]);

      // 构建映射
      const labMap = {};
      (labs || []).forEach(lab => { labMap[lab.id] = lab.name; });
      const userMap = {};
      (users || []).forEach(user => { userMap[user.id] = user.username; });

      // 格式化数据
      const list = (feedbacks || []).map(item => ({
        ...item,
        labName: labMap[item.labId] || `实验室${item.labId}`,
        userName: userMap[item.userId] || `用户${item.userId}`,
        createTimeStr: this.formatTime(item.createTime)
      }));

      this.setData({ list, labMap, userMap, loading: false, refreshing: false });
    } catch (e) {
      this.setData({ loading: false, refreshing: false });
    }
  },

  formatTime(time) {
    if (!time) return '-';
    return time.replace('T', ' ').substring(0, 16);
  },

  onRefresh() {
    this.setData({ refreshing: true });
    this.loadData();
  },

  /**
   * 渲染星星
   */
  renderStars(rating) {
    return '★'.repeat(rating || 5) + '☆'.repeat(5 - (rating || 5));
  }
});
