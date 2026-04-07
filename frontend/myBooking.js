const { get, post } = require('../../utils/request');
const { formatDate, getReservationStatusText, getReservationStatusClass } = require('../../utils/util');

Page({
  data: {
    activeTab: 'all',
    bookingList: [],
    loading: true,
    refreshing: false
  },

  onLoad(options) {
    this.fetchBookingList();
  },

  onShow() {
    this.fetchBookingList();
  },

  /**
   * 获取我的预约列表 - GET /reservation/my
   * 并行获取实验室列表、设备列表、评价列表以关联名称和评价状态
   */
  fetchBookingList() {
    this.setData({ loading: true });

    Promise.all([
      get('/reservation/my'),
      get('/lab/list', {}, { showError: false }).catch(() => []),
      get('/lab/device/list', {}, { showError: false }).catch(() => []),
      get('/feedback/my', {}, { showError: false }).catch(() => [])
    ])
      .then(([data, labData, deviceData, feedbackData]) => {
        const all = Array.isArray(data) ? data : [];
        const labs = Array.isArray(labData) ? labData : [];
        const devices = Array.isArray(deviceData) ? deviceData : [];
        const feedbacks = Array.isArray(feedbackData) ? feedbackData : [];
        // 构建 labId -> labName 映射
        const labMap = {};
        labs.forEach(lab => { labMap[lab.id] = lab.name; });
        // 构建 deviceId -> deviceName 映射
        const deviceMap = {};
        devices.forEach(device => { deviceMap[device.id] = device.name; });
        // 构建 reservationId -> 已评价 映射
        const reviewedMap = {};
        feedbacks.forEach(fb => { if (fb.reservationId) reviewedMap[fb.reservationId] = true; });
        // 处理数据格式
        const list = all.map(item => {
          // 将设备ID数组转换为设备名称数组
          let deviceNames = [];
          if (item.deviceIds && item.deviceIds.length > 0) {
            deviceNames = item.deviceIds.map(id => deviceMap[id] || `设备${id}`);
          }
          return {
            ...item,
            labName: labMap[item.labId] || `实验室 ${item.labId}`,
            deviceNames: deviceNames,
            hasReviewed: !!reviewedMap[item.id], // 是否已评价
            statusText: getReservationStatusText(item.status, item.confirmTime),
            statusClass: getReservationStatusClass(item.status, item.confirmTime),
            startTimeStr: formatDate(item.startTime),
            endTimeStr: formatDate(item.endTime)
          };
        });
        // 按tab过滤
        const filtered = this.filterByTab(list, this.data.activeTab);
        this.setData({
          bookingList: filtered,
          _allList: list,
          loading: false,
          refreshing: false
        });
      })
      .catch(() => {
        this.setData({ loading: false, refreshing: false });
      });
  },

  filterByTab(list, tab) {
    const now = new Date();
    if (tab === 'upcoming') {
      // 进行中：待审核(status=0) 或 已通过但未完成的预约（未签到且未过期）
      return list.filter(i => {
        if (i.status === 0) return true; // 待审核
        if (i.status === 1) {
          // 已通过但未签到且未过期
          const endTime = new Date(i.endTime);
          return !i.confirmTime && endTime > now;
        }
        return false;
      });
    }
    if (tab === 'history') {
      // 历史记录：已完成签到 或 已取消 或 已拒绝 或 已过期未签到
      return list.filter(i => {
        if (i.status === 2 || i.status === 3) return true; // 已拒绝/已取消
        if (i.status === 1 && i.confirmTime) return true; // 已完成签到
        if (i.status === 1) {
          // 已通过但未签到且已过期
          const endTime = new Date(i.endTime);
          return endTime <= now;
        }
        return false;
      });
    }
    return list;
  },

  onRefresh() {
    this.setData({ refreshing: true });
    this.fetchBookingList();
  },

  onSwitchTab(e) {
    const tab = e.currentTarget.dataset.tab;
    if (tab === this.data.activeTab) return;
    const filtered = this.filterByTab(this.data._allList || [], tab);
    this.setData({ activeTab: tab, bookingList: filtered });
  },

  /**
   * 取消预约 - POST /reservation/cancel/{id}
   */
  onCancelBooking(e) {
    const bookingId = e.currentTarget.dataset.id;
    wx.showModal({
      title: '确认取消',
      content: '确定要取消这个预约吗？',
      confirmColor: '#f5222d',
      success: (res) => {
        if (res.confirm) {
          wx.showLoading({ title: '取消中...' });
          post(`/reservation/cancel/${bookingId}`)
            .then(() => {
              wx.hideLoading();
              wx.showToast({ title: '取消成功', icon: 'success' });
              this.fetchBookingList();
            })
            .catch(() => wx.hideLoading());
        }
      }
    });
  },

  /**
   * 去评价
   */
  onReview(e) {
    const { id, labId } = e.currentTarget.dataset;
    wx.navigateTo({
      url: `/pages/review/review?bookingId=${id}&labId=${labId}`
    });
  },

  /**
   * 跳转到扫码页面
   */
  goToScan() {
    wx.switchTab({
      url: '/pages/scan/scan'
    });
  },

  goToBook() {
    wx.switchTab({ url: '/pages/labList/labList' });
  }
});

