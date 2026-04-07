const { post } = require('../../utils/request');

Page({
  data: {
    bookingId: '',
    labId: '',
    labName: '',
    rating: 5, // 默认5星
    content: '',
    submitting: false,
    tagList: [
      { id: 1, name: '设备齐全', selected: false },
      { id: 2, name: '环境整洁', selected: false },
      { id: 3, name: '服务周到', selected: false },
      { id: 4, name: '网络稳定', selected: false },
      { id: 5, name: '位置便利', selected: false }
    ],
    ratingTexts: ['很差', '较差', '一般', '较好', '非常好']
  },

  onLoad(options) {
    const { bookingId, labId, labName } = options;
    if (!bookingId || !labId) {
      wx.showToast({ title: '参数错误', icon: 'none' });
      setTimeout(() => wx.navigateBack(), 1500);
      return;
    }
    this.setData({ bookingId, labId, labName: labName || '实验室' });
  },

  /**
   * 点击星级评分
   */
  onSelectStar(e) {
    const star = e.currentTarget.dataset.star;
    this.setData({ rating: star });
  },

  onSelectTag(e) {
    const index = e.currentTarget.dataset.index;
    const tagList = this.data.tagList;
    tagList[index].selected = !tagList[index].selected;
    this.setData({ tagList });
  },

  onContentInput(e) {
    this.setData({ content: e.detail.value });
  },

  /**
   * 提交评价 - POST /feedback/submit
   * 参数: { labId, reservationId, rating, content }
   */
  onSubmit() {
    const { bookingId, labId, rating, content } = this.data;

    if (!content.trim()) {
      wx.showToast({ title: '请填写评价内容', icon: 'none' });
      return;
    }

    this.setData({ submitting: true });

    const body = {
      labId: Number(labId),
      reservationId: Number(bookingId),
      rating: rating,
      content: content.trim()
    };

    post('/feedback/submit', body, { showLoading: true })
      .then(() => {
        this.setData({ submitting: false });
        wx.showToast({
          title: '评价成功', icon: 'success', duration: 1500,
          success: () => {
            setTimeout(() => wx.navigateBack(), 1500);
          }
        });
      })
      .catch(() => {
        this.setData({ submitting: false });
      });
  }
});

