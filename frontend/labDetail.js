const { get } = require('../../utils/request');
const { formatDate, getDeviceStatusText } = require('../../utils/util');

Page({
  data: {
    labId: '',
    labInfo: {},
    deviceList: [],
    loading: true
  },

  onLoad(options) {
    const labId = options.id;
    if (!labId) {
      wx.showToast({ title: '实验室ID不存在', icon: 'none' });
      setTimeout(() => wx.navigateBack(), 1500);
      return;
    }
    this.setData({ labId });
    this.fetchData(labId);
  },

  /**
   * 并行获取实验室详情和设备列表
   * GET /lab/detail/{id}
   * GET /lab/{id}/devices
   */
  fetchData(labId) {
    this.setData({ loading: true });
    Promise.all([
      get(`/lab/detail/${labId}`),
      get(`/lab/${labId}/devices`)
    ])
      .then(([labInfo, deviceList]) => {
        const devices = (Array.isArray(deviceList) ? deviceList : []).map(d => ({
          ...d,
          statusText: getDeviceStatusText(d.status)
        }));
        this.setData({
          labInfo: labInfo || {},
          deviceList: devices,
          loading: false
        });
      })
      .catch(() => {
        this.setData({ loading: false });
      });
  },

  onBookLab() {
    const { labId, labInfo } = this.data;
    wx.navigateTo({
      url: `/pages/bookLab/bookLab?labId=${labId}&labName=${labInfo.name || ''}&labStatus=${labInfo.status !== undefined ? labInfo.status : ''}`
    });
  },

  onViewReviews() {
    const { labId, labInfo } = this.data;
    wx.navigateTo({
      url: `/pages/reviewList/reviewList?labId=${labId}&labName=${labInfo.name || ''}`
    });
  },

  onLeaveMessage() {
    const { labId, labInfo } = this.data;
    wx.navigateTo({
      url: `/pages/messageBoard/messageBoard?labId=${labId}&labName=${labInfo.name || ''}`
    });
  },

  onPreviewImage(e) {
    const current = e.currentTarget.dataset.src;
    wx.previewImage({ current, urls: [current] });
  },

  onShareAppMessage() {
    const { labInfo } = this.data;
    return {
      title: labInfo.name || '实验室详情',
      path: `/pages/labDetail/labDetail?id=${this.data.labId}`
    };
  }
});

