const { get, post } = require('../../utils/request');

Page({
  data: {
    labList: [],
    loading: false,
    refreshing: false,
    // 实验室弹窗控制
    showModal: false,
    isEdit: false,
    editId: null,
    form: {
      name: '',
      location: '',
      capacity: '',
      description: ''
    },
    submitting: false,
    // 设备面板
    showDevicePanel: false,
    currentLabId: null,
    currentLabName: '',
    deviceList: [],
    deviceLoading: false,
    // 设备新增/编辑弹窗
    showDeviceModal: false,
    isDeviceEdit: false,
    editDeviceId: null,
    deviceForm: { name: '', status: 1 },
    deviceSubmitting: false
  },

  onLoad() {
    this.checkRole();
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

  /** GET /lab/list */
  async loadList() {
    this.setData({ loading: true });
    try {
      const data = await get('/lab/list');
      this.setData({ labList: data || [] });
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

  /** 打开新增弹窗 */
  onAdd() {
    this.setData({
      showModal: true,
      isEdit: false,
      editId: null,
      form: { name: '', location: '', capacity: '', description: '' }
    });
  },

  /** 打开编辑弹窗 */
  onEdit(e) {
    const item = e.currentTarget.dataset.item;
    this.setData({
      showModal: true,
      isEdit: true,
      editId: item.id,
      form: {
        name: item.name || '',
        location: item.location || '',
        capacity: String(item.capacity || ''),
        description: item.description || ''
      }
    });
  },

  onCloseModal() {
    this.setData({ showModal: false });
  },

  onNameInput(e) { this.setData({ 'form.name': e.detail.value }); },
  onLocationInput(e) { this.setData({ 'form.location': e.detail.value }); },
  onCapacityInput(e) { this.setData({ 'form.capacity': e.detail.value }); },
  onDescInput(e) { this.setData({ 'form.description': e.detail.value }); },

  /** POST /admin/lab/status/{id} - 切换实验室状态 */
  async onToggleStatus(e) {
    const { id, status } = e.currentTarget.dataset;
    // status: -1表示null(视为开放), 1=开放, 0=关闭
    const newStatus = (status === -1 || status === 1) ? 0 : 1;
    
    wx.showModal({
      title: '确认操作',
      content: `确定要${newStatus === 1 ? '开放' : '关闭'}该实验室吗？`,
      success: async (res) => {
        if (res.confirm) {
          try {
            wx.showLoading({ title: '更新中...' });
            await post(`/admin/lab/status/${id}`, { status: newStatus });
            wx.hideLoading();
            wx.showToast({ title: '更新成功', icon: 'success' });
            this.loadList();
          } catch (err) {
            wx.hideLoading();
          }
        }
      }
    });
  },

  /** POST /admin/lab/create 或 /admin/lab/update/{id} */
  async onSubmit() {
    const { form, isEdit, editId } = this.data;
    if (!form.name.trim()) {
      wx.showToast({ title: '实验室名称不能为空', icon: 'none' }); return;
    }

    const body = {
      name: form.name.trim(),
      location: form.location.trim(),
      capacity: form.capacity ? Number(form.capacity) : undefined,
      description: form.description.trim()
    };

    this.setData({ submitting: true });
    try {
      if (isEdit) {
        await post(`/admin/lab/update/${editId}`, body);
        wx.showToast({ title: '修改成功', icon: 'success' });
      } else {
        await post('/admin/lab/create', body);
        wx.showToast({ title: '创建成功', icon: 'success' });
      }
      this.setData({ showModal: false });
      await this.loadList();
    } catch (e) {
      // 错误由 request.js 统一处理
    } finally {
      this.setData({ submitting: false });
    }
  },

  /** POST /admin/lab/delete/{id} */
  onDelete(e) {
    const { id, name } = e.currentTarget.dataset;
    wx.showModal({
      title: '确认删除',
      content: `确定删除实验室「${name}」吗？此操作不可恢复！`,
      confirmColor: '#ff5252',
      success: async (res) => {
        if (res.confirm) {
          try {
            await post(`/admin/lab/delete/${id}`, {});
            wx.showToast({ title: '删除成功', icon: 'success' });
            await this.loadList();
          } catch (e) {}
        }
      }
    });
  },

  // ========== 设备管理 ==========

  /** 打开设备面板 */
  async onViewDevices(e) {
    const { id, name } = e.currentTarget.dataset;
    this.setData({
      showDevicePanel: true,
      currentLabId: id,
      currentLabName: name,
      deviceList: [],
      deviceLoading: true
    });
    await this.loadDevices(id);
  },

  /** 加载设备列表 GET /admin/device/list/{labId} */
  async loadDevices(labId) {
    this.setData({ deviceLoading: true });
    try {
      const data = await get(`/admin/device/list/${labId}`);
      this.setData({ deviceList: data || [] });
    } catch (e) {
      wx.showToast({ title: '设备加载失败', icon: 'none' });
    } finally {
      this.setData({ deviceLoading: false });
    }
  },

  onCloseDevicePanel() {
    this.setData({ showDevicePanel: false });
  },

  /** 新增设备 */
  onDeviceAdd() {
    this.setData({
      showDeviceModal: true,
      isDeviceEdit: false,
      editDeviceId: null,
      deviceForm: { name: '', status: 1 }
    });
  },

  /** 编辑设备 */
  onDeviceEdit(e) {
    const item = e.currentTarget.dataset.item;
    this.setData({
      showDeviceModal: true,
      isDeviceEdit: true,
      editDeviceId: item.id,
      deviceForm: { name: item.name || '', status: item.status ?? 1 }
    });
  },

  onCloseDeviceModal() {
    this.setData({ showDeviceModal: false });
  },

  onDeviceNameInput(e) { this.setData({ 'deviceForm.name': e.detail.value }); },
  onDeviceStatusChange(e) { this.setData({ 'deviceForm.status': e.detail.value ? 1 : 0 }); },

  /** 提交设备（新增/编辑） */
  async onDeviceSubmit() {
    const { deviceForm, isDeviceEdit, editDeviceId, currentLabId } = this.data;
    if (!deviceForm.name.trim()) {
      wx.showToast({ title: '设备名称不能为空', icon: 'none' }); return;
    }
    this.setData({ deviceSubmitting: true });
    try {
      if (isDeviceEdit) {
        await post(`/admin/device/update/${editDeviceId}`, {
          name: deviceForm.name.trim(),
          status: deviceForm.status
        });
        wx.showToast({ title: '修改成功', icon: 'success' });
      } else {
        await post('/admin/device/create', {
          labId: currentLabId,
          name: deviceForm.name.trim(),
          status: deviceForm.status
        });
        wx.showToast({ title: '创建成功', icon: 'success' });
      }
      this.setData({ showDeviceModal: false });
      await this.loadDevices(currentLabId);
    } catch (e) {
      // 错误由 request.js 统一处理
    } finally {
      this.setData({ deviceSubmitting: false });
    }
  },

  /** 删除设备 */
  onDeviceDelete(e) {
    const { id, name } = e.currentTarget.dataset;
    wx.showModal({
      title: '确认删除',
      content: `确定删除设备「${name}」吗？`,
      confirmColor: '#ff5252',
      success: async (res) => {
        if (res.confirm) {
          try {
            await post(`/admin/device/delete/${id}`, {});
            wx.showToast({ title: '删除成功', icon: 'success' });
            await this.loadDevices(this.data.currentLabId);
          } catch (e) {}
        }
      }
    });
  }
});
