const { get } = require('../../utils/request');

Page({
  data: {
    labList: [],
    searchKeyword: '',
    loading: true,
    refreshing: false,
    // 公告相关
    announcements: [],
    currentAnnouncementIndex: 0,
    // 智能推荐相关
    recommendations: [],
    loadingRecommend: true
  },

  onLoad(options) {
    this.fetchLabList();
    this.fetchAnnouncements();
    this.fetchRecommendations();
  },

  onShow() {
    if (this.data.labList.length === 0) {
      this.fetchLabList();
    }
    this.fetchAnnouncements();
    this.fetchRecommendations();
  },

  onUnload() {
    // 清除公告轮播定时器
    if (this.announcementTimer) {
      clearInterval(this.announcementTimer);
    }
  },

  /**
   * 获取公告列表 - GET /announcement/list
   */
  fetchAnnouncements() {
    get('/announcement/list', {}, { showError: false })
      .then(data => {
        const list = Array.isArray(data) ? data.slice(0, 5) : []; // 最多显示5条
        this.setData({ announcements: list });
        // 启动轮播
        this.startAnnouncementCarousel();
      })
      .catch(() => {
        this.setData({ announcements: [] });
      });
  },

  /**
   * 公告轮播
   */
  startAnnouncementCarousel() {
    if (this.announcementTimer) {
      clearInterval(this.announcementTimer);
    }
    if (this.data.announcements.length > 1) {
      this.announcementTimer = setInterval(() => {
        const nextIndex = (this.data.currentAnnouncementIndex + 1) % this.data.announcements.length;
        this.setData({ currentAnnouncementIndex: nextIndex });
      }, 4000); // 每4秒切换
    }
  },

  /**
   * 点击公告跳转详情
   */
  onAnnouncementTap(e) {
    const id = e.currentTarget.dataset.id;
    wx.navigateTo({ url: `/pages/announcementDetail/announcementDetail?id=${id}` });
  },

  /**
   * 查看更多公告
   */
  onMoreAnnouncement() {
    wx.navigateTo({ url: '/pages/announcement/announcement' });
  },

  /**
   * 获取实验室列表 - GET /lab/list
   */
  fetchLabList() {
    this.setData({ loading: true });

    get('/lab/list')
      .then(data => {
        const list = Array.isArray(data) ? data : [];
        // 本地搜索过滤
        const keyword = this.data.searchKeyword.trim().toLowerCase();
        const filtered = keyword
          ? list.filter(item => item.name && item.name.toLowerCase().includes(keyword))
          : list;
        this.setData({
          labList: filtered,
          loading: false,
          refreshing: false
        });
      })
      .catch(() => {
        this.setData({ loading: false, refreshing: false });
      });
  },

  onRefresh() {
    this.setData({ refreshing: true });
    this.fetchLabList();
  },

  refreshList() {
    this.setData({ labList: [] });
    this.fetchLabList();
  },

  onSearchInput(e) {
    this.setData({ searchKeyword: e.detail.value });
  },

  onSearch() {
    this.fetchLabList();
  },

  onLabClick(e) {
    const labId = e.currentTarget.dataset.id;
    wx.navigateTo({ url: `/pages/labDetail/labDetail?id=${labId}` });
  },

  /**
   * 获取智能推荐 - GET /smart/recommend
   */
  fetchRecommendations() {
    this.setData({ loadingRecommend: true });
    get('/smart/recommend', {}, { showError: false })
      .then(data => {
        const list = Array.isArray(data) ? data : [];
        this.setData({ 
          recommendations: list,
          loadingRecommend: false 
        });
      })
      .catch(() => {
        this.setData({ 
          recommendations: [],
          loadingRecommend: false 
        });
      });
  },

  /**
   * 点击推荐项进入预约页面
   */
  onRecommendTap(e) {
    const { labId, timeSlot } = e.currentTarget.dataset;
    // 从推荐数据中获取实验室状态
    const item = this.data.recommendations.find(r => r.lab && r.lab.id == labId);
    const labStatus = item && item.lab ? (item.lab.status !== undefined ? item.lab.status : '') : '';
    
    // 跳转到预约页面，并传入推荐的时间段参数
    wx.navigateTo({ 
      url: `/pages/bookLab/bookLab?labId=${labId}&labName=${item && item.lab ? item.lab.name : ''}&labStatus=${labStatus}&recommendTimeSlot=${encodeURIComponent(timeSlot)}` 
    });
  }
});

