const { get, post } = require('../../utils/request');

Page({
  data: {
    reservationList: [],
    loading: false,
    refreshing: false,
    // 审核弹窗
    showAuditModal: false,
    auditId: null,
    auditAction: '', // 'pass' 或 'reject'
    auditRemark: '',
    submitting: false
  },

  onLoad() {
    this.checkRole();
    this.loadList();
  },

  onShow() {
    this.loadList();
  },

  /** 校验管理员权限 */
  checkRole() {
    const role = wx.getStorageSync('userRole');
    if (role < 1) {
      wx.showToast({ title: '无权限访问', icon: 'none' });
      setTimeout(() => wx.navigateBack(), 1500);
    }
  },

  /** 获取异常预约列表 */
  async loadList() {
    this.setData({ loading: true });
    try {
      const data = await get('/admin/reservation/abnormal');
      // 获取实验室信息
      const labList = await get('/lab/list');
      const labMap = {};
      if (Array.isArray(labList)) {
        labList.forEach(lab => {
          labMap[lab.id] = lab;
        });
      }
      
      // 合并数据
      const list = (data || []).map(item => ({
        ...item,
        labName: labMap[item.labId]?.name || '未知实验室'
      }));
      
      this.setData({ 
        reservationList: list,
        loading: false,
        refreshing: false
      });
    } catch (e) {
      this.setData({ loading: false, refreshing: false });
    }
  },

  onRefresh() {
    this.setData({ refreshing: true });
    this.loadList();
  },

  /** 打开审核弹窗 */
  onAudit(e) {
    const { id, action } = e.currentTarget.dataset;
    this.setData({
      showAuditModal: true,
      auditId: id,
      auditAction: action,
      auditRemark: ''
    });
  },

  onCloseModal() {
    this.setData({ showAuditModal: false });
  },

  onRemarkInput(e) {
    this.setData({ auditRemark: e.detail.value });
  },

  /** 提交审核 */
  async onSubmitAudit() {
    const { auditId, auditAction, auditRemark } = this.data;
    const status = auditAction === 'pass' ? 1 : 2;
    
    this.setData({ submitting: true });
    
    try {
      await post(`/admin/reservation/audit/${auditId}`, {
        status,
        remark: auditRemark
      });
      
      wx.showToast({ 
        title: status === 1 ? '已通过' : '已拒绝', 
        icon: 'success' 
      });
      
      this.setData({ 
        showAuditModal: false, 
        submitting: false 
      });
      this.loadList();
    } catch (e) {
      this.setData({ submitting: false });
    }
  },

  /** 格式化日期时间 */
  formatDateTime(dateTimeStr) {
    if (!dateTimeStr) return '';
    const date = new Date(dateTimeStr);
    const month = (date.getMonth() + 1).toString().padStart(2, '0');
    const day = date.getDate().toString().padStart(2, '0');
    const hour = date.getHours().toString().padStart(2, '0');
    const minute = date.getMinutes().toString().padStart(2, '0');
    return `${month}-${day} ${hour}:${minute}`;
  }
});
