const { get } = require('../../utils/request');
const { formatDate } = require('../../utils/util');

Page({
  data: {
    labId: '',
    labName: '',
    reviewList: [],
    loading: true,
    refreshing: false
  },

  onLoad(options) {
    const { labId, labName } = options;
    this.setData({ labId: labId || '', labName: labName || '' });
    this.fetchReviewList(labId);
  },

  /**
   * 获取评价列表 - GET /feedback/lab/{labId}
   */
  fetchReviewList(labId) {
    if (!labId) {
      this.setData({ loading: false });
      return;
    }
    this.setData({ loading: true });

    get(`/feedback/lab/${labId}`)
      .then(data => {
        const list = (Array.isArray(data) ? data : []).map(item => ({
          ...item,
          createTimeStr: formatDate(item.createTime)
        }));
        this.setData({ reviewList: list, loading: false, refreshing: false });
      })
      .catch(() => {
        this.setData({ loading: false, refreshing: false });
      });
  },

  onRefresh() {
    this.setData({ refreshing: true });
    this.fetchReviewList(this.data.labId);
  }
});

