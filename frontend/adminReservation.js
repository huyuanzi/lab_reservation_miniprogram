const { get, post } = require('../../utils/request');
const { getReservationStatusText, getReservationStatusClass, formatDate } = require('../../utils/util');

Page({
  data: {
    list: [],
    loading: false,
    refreshing: false,
    // 当前筛选：all/pending
    filter: 'pending',
    // 审核弹窗
    showAuditModal: false,
    auditItem: null,
    auditStatus: 1,   // 1=通过 2=拒绝
    remark: '',
    submitting: false
  },

  onLoad() {
    this.checkRole();
    this.loadList();
  },

  checkRole() {
    const role = wx.getStorageSync('userRole');
    if (role < 1) {
      wx.showToast({ title: '无权限访问', icon: 'none' });
      setTimeout(() => wx.navigateBack(), 1500);
    }
  },

  /** GET /admin/reservation/list */
  async loadList() {
    this.setData({ loading: true });
    try {
      const data = await get('/admin/reservation/list');
      const all = (data || []).map(item => ({
        ...item,
        statusText: getReservationStatusText(item.status),
        statusClass: getReservationStatusClass(item.status),
        startTimeStr: formatDate(item.startTime),
        endTimeStr: formatDate(item.endTime)
      }));
      // 筛选：pending=待审核(status===0)
      const filtered = this.data.filter === 'pending'
        ? all.filter(i => i.status === 0)
        : all;
      this.setData({ list: filtered, _allList: all });
    } catch (e) {
      wx.showToast({ title: '加载失败', icon: 'none' });
    } finally {
      this.setData({ loading: false, refreshing: false });
    }
  },

  async onRefresh() {
    this.setData({ refreshing: true });
    await this.loadList();
  },

  onFilterChange(e) {
    const filter = e.currentTarget.dataset.filter;
    const all = this.data._allList || [];
    const filtered = filter === 'pending' ? all.filter(i => i.status === 0) : all;
    this.setData({ filter, list: filtered });
  },

  /** 打开审核弹窗 */
  onOpenAudit(e) {
    const item = e.currentTarget.dataset.item;
    this.setData({
      showAuditModal: true,
      auditItem: item,
      auditStatus: 1,
      remark: ''
    });
  },

  onCloseAudit() {
    this.setData({ showAuditModal: false, auditItem: null });
  },

  onSelectStatus(e) {
    this.setData({ auditStatus: Number(e.currentTarget.dataset.status) });
  },

  onRemarkInput(e) {
    this.setData({ remark: e.detail.value });
  },

  /** POST /admin/reservation/audit/{id} */
  async onSubmitAudit() {
    const { auditItem, auditStatus, remark } = this.data;
    if (!auditItem) return;

    this.setData({ submitting: true });
    try {
      await post(`/admin/reservation/audit/${auditItem.id}`, {
        status: auditStatus,
        remark: remark.trim() || undefined
      });
      const label = auditStatus === 1 ? '已通过' : '已拒绝';
      wx.showToast({ title: `审核${label}`, icon: 'success' });
      this.setData({ showAuditModal: false, auditItem: null });
      await this.loadList();
    } catch (e) {
      // 错误由 request.js 统一处理
    } finally {
      this.setData({ submitting: false });
    }
  }
});
