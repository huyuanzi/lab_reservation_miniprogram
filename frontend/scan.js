const { post } = require('../../utils/request');

Page({
  data: {
    scanResult: '',
    labId: null,
    labName: '',
    confirming: false
  },

  onLoad() {},

  onShow() {},

  /**
   * 调用微信扫码
   * 实验室二维码格式：LAB_{labId}，如 LAB_1, LAB_2
   */
  onScanCode() {
    wx.scanCode({
      onlyFromCamera: false,
      scanType: ['qrCode', 'barCode'],
      success: (res) => {
        const result = res.result;
        this.setData({ scanResult: result });
        
        // 解析实验室ID
        if (result && result.startsWith('LAB_')) {
          const labId = parseInt(result.replace('LAB_', ''), 10);
          if (!isNaN(labId)) {
            this.setData({ 
              labId: labId,
              labName: `实验室 ${labId}`
            });
            wx.showToast({ title: '扫码成功', icon: 'success' });
          } else {
            this.setData({ labId: null, labName: '' });
            wx.showToast({ title: '无效的二维码', icon: 'none' });
          }
        } else {
          this.setData({ labId: null, labName: '' });
          wx.showToast({ title: '请扫描实验室二维码', icon: 'none' });
        }
      },
      fail: (err) => {
        if (err.errMsg !== 'scanCode:fail cancel') {
          wx.showToast({ title: '扫码失败', icon: 'none' });
        }
      }
    });
  },

  /**
   * 确认签到 - POST /reservation/confirm-by-lab
   * 参数: { labId }
   * 返回: Reservation
   */
  onConfirm() {
    const { labId } = this.data;
    if (!labId) {
      wx.showToast({ title: '请先扫描实验室二维码', icon: 'none' });
      return;
    }
    this.setData({ confirming: true });

    post('/reservation/confirm-by-lab', { labId: labId }, { showLoading: true })
      .then((res) => {
        this.setData({ confirming: false, scanResult: '', labId: null, labName: '' });
        wx.showToast({ title: '签到成功！', icon: 'success' });
      })
      .catch(() => {
        this.setData({ confirming: false });
      });
  }
});

