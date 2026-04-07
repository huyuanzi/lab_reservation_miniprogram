const { get, post } = require('../../utils/request');

Page({
  data: {
    ruleList: [],
    loading: false,
    refreshing: false,
    // 弹窗控制
    showModal: false,
    isEdit: false,
    editId: null,
    // 表单数据
    form: {
      name: '',
      ruleType: 'DURATION',
      description: '',
      ruleConfig: '',
      priority: 0
    },
    // 规则类型选项
    ruleTypes: [
      { value: 'DURATION', label: '单次预约时长限制' },
      { value: 'DAILY_COUNT', label: '单日预约次数限制' },
      { value: 'TIME_RANGE', label: '预约时间范围限制' },
      { value: 'CONFLICT', label: '时段冲突检测' }
    ],
    ruleTypeIndex: 0,
    ruleTypeLabel: '单次预约时长限制',
    // 默认配置示例
    configExamples: {
      DURATION: '{"maxHours": 2}',
      DAILY_COUNT: '{"maxCount": 3}',
      TIME_RANGE: '{"startTime": "08:00", "endTime": "22:00"}',
      CONFLICT: '{}'
    },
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

  /** 获取审核规则列表 */
  async loadList() {
    this.setData({ loading: true });
    try {
      const data = await get('/admin/audit-rule/list');
      this.setData({ 
        ruleList: data || [],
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

  /** 打开新增弹窗 */
  onAdd() {
    const defaultConfig = this.data.configExamples.DURATION;
    this.setData({
      showModal: true,
      isEdit: false,
      editId: null,
      form: {
        name: '',
        ruleType: 'DURATION',
        description: '',
        ruleConfig: defaultConfig,
        priority: 0
      },
      ruleTypeIndex: 0,
      ruleTypeLabel: '单次预约时长限制'
    });
  },

  /** 打开编辑弹窗 */
  onEdit(e) {
    const item = e.currentTarget.dataset.item;
    const ruleTypes = this.data.ruleTypes;
    const index = ruleTypes.findIndex(t => t.value === item.ruleType);
    this.setData({
      showModal: true,
      isEdit: true,
      editId: item.id,
      form: {
        name: item.name || '',
        ruleType: item.ruleType || 'DURATION',
        description: item.description || '',
        ruleConfig: item.ruleConfig || '{}',
        priority: item.priority || 0
      },
      ruleTypeIndex: index >= 0 ? index : 0,
      ruleTypeLabel: index >= 0 ? ruleTypes[index].label : '单次预约时长限制'
    });
  },

  onCloseModal() {
    this.setData({ showModal: false });
  },

  /** 规则类型改变 */
  onRuleTypeChange(e) {
    const index = parseInt(e.detail.value);
    const ruleType = this.data.ruleTypes[index].value;
    const configExample = this.data.configExamples[ruleType];
    this.setData({ 
      'form.ruleType': ruleType,
      'form.ruleConfig': configExample,
      ruleTypeIndex: index,
      ruleTypeLabel: this.data.ruleTypes[index].label
    });
  },

  onNameInput(e) { this.setData({ 'form.name': e.detail.value }); },
  onDescInput(e) { this.setData({ 'form.description': e.detail.value }); },
  onConfigInput(e) { this.setData({ 'form.ruleConfig': e.detail.value }); },
  onPriorityInput(e) { 
    const val = parseInt(e.detail.value) || 0;
    this.setData({ 'form.priority': val }); 
  },

  /** 提交表单 */
  async onSubmit() {
    const { form, isEdit, editId } = this.data;
    
    if (!form.name.trim()) {
      wx.showToast({ title: '规则名称不能为空', icon: 'none' });
      return;
    }
    if (!form.ruleConfig.trim()) {
      wx.showToast({ title: '规则配置不能为空', icon: 'none' });
      return;
    }
    // 验证JSON格式
    try {
      JSON.parse(form.ruleConfig);
    } catch (e) {
      wx.showToast({ title: '规则配置必须是有效的JSON格式', icon: 'none' });
      return;
    }

    this.setData({ submitting: true });
    
    try {
      if (isEdit) {
        await post(`/admin/audit-rule/update/${editId}`, form);
        wx.showToast({ title: '修改成功', icon: 'success' });
      } else {
        await post('/admin/audit-rule/create', form);
        wx.showToast({ title: '创建成功', icon: 'success' });
      }
      this.setData({ showModal: false, submitting: false });
      this.loadList();
    } catch (e) {
      this.setData({ submitting: false });
    }
  },

  /** 切换规则状态 */
  async onToggleStatus(e) {
    const { id } = e.currentTarget.dataset;
    try {
      wx.showLoading({ title: '更新中...' });
      await post(`/admin/audit-rule/toggle/${id}`, {});
      wx.hideLoading();
      wx.showToast({ title: '更新成功', icon: 'success' });
      this.loadList();
    } catch (e) {
      wx.hideLoading();
    }
  },

  /** 删除规则 */
  onDelete(e) {
    const { id, name } = e.currentTarget.dataset;
    wx.showModal({
      title: '确认删除',
      content: `确定删除规则「${name}」吗？`,
      confirmColor: '#ff5252',
      success: async (res) => {
        if (res.confirm) {
          try {
            await post(`/admin/audit-rule/delete/${id}`, {});
            wx.showToast({ title: '删除成功', icon: 'success' });
            this.loadList();
          } catch (e) {}
        }
      }
    });
  },

  /** 获取规则类型标签 */
  getRuleTypeLabel(type) {
    const map = {
      'DURATION': '时长限制',
      'DAILY_COUNT': '次数限制',
      'TIME_RANGE': '时间范围',
      'CONFLICT': '冲突检测'
    };
    return map[type] || type;
  }
});
