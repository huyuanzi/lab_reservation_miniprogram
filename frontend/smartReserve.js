/**
 * 智能化预约功能 - 框架预留
 * TODO: 以下功能待后续实现：
 *   1. 智能推荐：GET /smart/recommend?date=xxx
 *   2. 冲突检测：POST /smart/check-conflict
 *   3. 预约提醒：GET /smart/reminders
 *   4. 审核规则：GET /smart/audit-rules
 *   5. 智能审核：POST /smart/auto-audit/{reservationId}
 */
const { get, post } = require('../../utils/request');

Page({
  data: {
    // 智能推荐数据
    recommendations: [],
    // 冲突检测结果
    conflictResult: null,
    // 提醒列表
    reminders: [],
    // 审核规则
    auditRules: null,
    // 选择日期
    selectedDate: '',
    // 加载状态
    loadingRecommend: false,
    loadingConflict: false,
    loadingReminders: false,
    // 冲突检测参数
    conflictDeviceId: '',
    conflictStartTime: '',
    conflictEndTime: '',
    // 当前激活Tab
    activeTab: 0
  },

  onLoad() {
    const today = new Date();
    const dateStr = `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, '0')}-${String(today.getDate()).padStart(2, '0')}`;
    this.setData({ selectedDate: dateStr });
    // TODO: 初始化时可加载推荐和提醒
    // this.loadRecommendations();
    // this.loadReminders();
  },

  onTabChange(e) {
    this.setData({ activeTab: e.currentTarget.dataset.index });
  },

  onDateChange(e) {
    this.setData({ selectedDate: e.detail.value });
  },

  /**
   * TODO: 智能推荐 - 调用 GET /smart/recommend?date=xxx
   */
  async onLoadRecommendations() {
    wx.showToast({ title: '功能开发中', icon: 'none' });
    // this.setData({ loadingRecommend: true });
    // try {
    //   const { selectedDate } = this.data;
    //   const data = await get(`/smart/recommend${selectedDate ? `?date=${selectedDate}` : ''}`);
    //   this.setData({ recommendations: data || [] });
    // } catch (e) {}
    // finally { this.setData({ loadingRecommend: false }); }
  },

  /**
   * TODO: 冲突检测 - 调用 POST /smart/check-conflict
   */
  async onCheckConflict() {
    wx.showToast({ title: '功能开发中', icon: 'none' });
    // const { conflictDeviceId, conflictStartTime, conflictEndTime } = this.data;
    // if (!conflictStartTime || !conflictEndTime) {
    //   wx.showToast({ title: '请选择时间段', icon: 'none' }); return;
    // }
    // this.setData({ loadingConflict: true });
    // try {
    //   const body = { startTime: conflictStartTime, endTime: conflictEndTime };
    //   if (conflictDeviceId) body.deviceId = Number(conflictDeviceId);
    //   const data = await post('/smart/check-conflict', body);
    //   this.setData({ conflictResult: data });
    // } catch (e) {}
    // finally { this.setData({ loadingConflict: false }); }
  },

  /**
   * TODO: 获取提醒 - 调用 GET /smart/reminders
   */
  async onLoadReminders() {
    wx.showToast({ title: '功能开发中', icon: 'none' });
    // this.setData({ loadingReminders: true });
    // try {
    //   const data = await get('/smart/reminders');
    //   this.setData({ reminders: data || [] });
    // } catch (e) {}
    // finally { this.setData({ loadingReminders: false }); }
  },

  /**
   * TODO: 获取审核规则 - 调用 GET /smart/audit-rules
   */
  async onLoadAuditRules() {
    wx.showToast({ title: '功能开发中', icon: 'none' });
    // try {
    //   const data = await get('/smart/audit-rules');
    //   this.setData({ auditRules: data });
    // } catch (e) {}
  },

  onConflictDeviceInput(e) { this.setData({ conflictDeviceId: e.detail.value }); },
  onConflictStartInput(e) { this.setData({ conflictStartTime: e.detail.value }); },
  onConflictEndInput(e) { this.setData({ conflictEndTime: e.detail.value }); }
});
