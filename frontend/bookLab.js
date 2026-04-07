const { get, post } = require('../../utils/request');

Page({
  data: {
    labId: '',
    labName: '',
    labStatus: null,         // 实验室状态：null或1-开放，0-关闭
    deviceList: [],          // 仅包含正常状态(status=1)的设备，每项带 selected 标志
    dateList: [],
    timeList: [
      { time: '08:00', label: '08:00' },
      { time: '09:00', label: '09:00' },
      { time: '10:00', label: '10:00' },
      { time: '11:00', label: '11:00' },
      { time: '14:00', label: '14:00' },
      { time: '15:00', label: '15:00' },
      { time: '16:00', label: '16:00' },
      { time: '17:00', label: '17:00' },
      { time: '19:00', label: '19:00' },
      { time: '20:00', label: '20:00' }
    ],
    selectedDate: '',
    selectedStartTime: '',
    selectedEndTime: '',
    submitting: false
  },

  onLoad(options) {
    const labId = options.labId;
    const labName = options.labName || '实验室';
    const labStatus = options.labStatus !== '' ? Number(options.labStatus) : null;
    const recommendTimeSlot = options.recommendTimeSlot || '';
    if (!labId) {
      wx.showToast({ title: '实验室信息错误', icon: 'none' });
      setTimeout(() => wx.navigateBack(), 1500);
      return;
    }
    this.setData({ labId, labName, labStatus });
    this.generateDateList();
    this.fetchDeviceList(labId);
    // 如果有推荐时间段，自动选中
    if (recommendTimeSlot) {
      this.autoSelectTimeSlot(recommendTimeSlot);
    }
  },

  /**
   * 根据推荐时间段自动选择时间
   */
  autoSelectTimeSlot(timeSlot) {
    const timeSlotMap = {
      '上午': ['08:00', '12:00'],
      '下午': ['14:00', '18:00'],
      '晚上': ['19:00', '22:00']
    };
    const timeRange = timeSlotMap[timeSlot];
    if (timeRange) {
      this.setData({
        selectedStartTime: timeRange[0],
        selectedEndTime: timeRange[1]
      });
    }
  },

  generateDateList() {
    const dates = [];
    const weeks = ['周日', '周一', '周二', '周三', '周四', '周五', '周六'];
    const today = new Date();
    for (let i = 0; i < 7; i++) {
      const date = new Date(today);
      date.setDate(today.getDate() + i);
      const m = date.getMonth() + 1;
      const d = date.getDate();
      const dateStr = `${date.getFullYear()}-${String(m).padStart(2,'0')}-${String(d).padStart(2,'0')}`;
      dates.push({
        date: dateStr,
        day: `${m}/${d}`,
        week: i === 0 ? '今天' : weeks[date.getDay()]
      });
    }
    this.setData({ dateList: dates, selectedDate: dates[0].date });
  },

  /**
   * 获取设备列表 - GET /lab/{id}/devices（仅显示正常状态的设备）
   */
  fetchDeviceList(labId) {
    get(`/lab/${labId}/devices`, {}, { showError: false })
      .then(data => {
        const list = Array.isArray(data)
          ? data.filter(d => d.status === 1).map(d => ({ ...d, selected: false }))
          : [];
        this.setData({ deviceList: list });
      })
      .catch(() => {});
  },

  onSelectDate(e) {
    const item = e.currentTarget.dataset.item;
    this.setData({ selectedDate: item.date, selectedStartTime: '', selectedEndTime: '' });
  },

  // 从 timeList 中取实际时间字符串，而非下标索引
  onSelectStartTime(e) {
    const idx = e.detail.value;
    this.setData({ selectedStartTime: this.data.timeList[idx].time });
  },

  onSelectEndTime(e) {
    const idx = e.detail.value;
    this.setData({ selectedEndTime: this.data.timeList[idx].time });
  },

  // 多选设备：点击切换选中状态
  onSelectDevice(e) {
    const id = Number(e.currentTarget.dataset.id);
    const deviceList = this.data.deviceList.map(d => {
      if (Number(d.id) === id) {
        return Object.assign({}, d, { selected: !d.selected });
      }
      return d;
    });
    this.setData({ deviceList });
  },

  /**
   * 提交预约 - POST /reservation/create
   * 一条预约记录对应一个实验室，deviceIds 为可选的多设备列表
   */
  async onSubmit() {
    const { labId, labStatus, selectedDate, selectedStartTime, selectedEndTime, deviceList } = this.data;

    // 检查实验室状态
    if (labStatus !== null && labStatus === 0) {
      wx.showModal({
        title: '无法预约',
        content: '该实验室已关闭，暂时无法预约',
        showCancel: false,
        confirmText: '知道了'
      });
      return;
    }

    if (!selectedDate || !selectedStartTime || !selectedEndTime) {
      wx.showToast({ title: '请选择日期和开始/结束时间', icon: 'none' });
      return;
    }
    if (selectedStartTime >= selectedEndTime) {
      wx.showToast({ title: '结束时间需晚于开始时间', icon: 'none' });
      return;
    }

    const startTime = `${selectedDate}T${selectedStartTime}:00`;
    const endTime   = `${selectedDate}T${selectedEndTime}:00`;
    const deviceIds = deviceList.filter(d => d.selected).map(d => Number(d.id));

    this.setData({ submitting: true });

    try {
      await post('/reservation/create', {
        labId: Number(labId),
        deviceIds,
        startTime,
        endTime
      }, { showLoading: true });

      this.setData({ submitting: false });
      wx.showToast({ title: '预约成功，等待审核', icon: 'success', duration: 1500 });
      setTimeout(() => wx.switchTab({ url: '/pages/myBooking/myBooking' }), 1500);
    } catch (e) {
      this.setData({ submitting: false });
    }
  }
});
