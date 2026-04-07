const { get, post } = require('../../utils/request');

Page({
  data: {
    list: [],
    loading: false,
    refreshing: false,
    // 弹窗
    showModal: false,
    isEdit: false,
    editId: null,
    form: {
      title: '',
      content: ''
    },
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

  async loadList() {
    this.setData({ loading: true });
    try {
      const data = await get('/announcement/admin/all');
      this.setData({ list: data || [] });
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

  // 新增公告
  onAdd() {
    this.setData({
      showModal: true,
      isEdit: false,
      editId: null,
      form: { title: '', content: '' }
    });
  },

  // 编辑公告
  onEdit(e) {
    const item = e.currentTarget.dataset.item;
    this.setData({
      showModal: true,
      isEdit: true,
      editId: item.id,
      form: {
        title: item.title || '',
        content: item.content || ''
      }
    });
  },

  onCloseModal() {
    this.setData({ showModal: false });
  },

  onTitleInput(e) { this.setData({ 'form.title': e.detail.value }); },
  onContentInput(e) { this.setData({ 'form.content': e.detail.value }); },

  // 提交
  async onSubmit() {
    const { form, isEdit, editId } = this.data;
    if (!form.title.trim()) {
      wx.showToast({ title: '标题不能为空', icon: 'none' }); return;
    }
    if (!form.content.trim()) {
      wx.showToast({ title: '内容不能为空', icon: 'none' }); return;
    }

    this.setData({ submitting: true });
    try {
      if (isEdit) {
        await post(`/announcement/admin/update/${editId}`, {
          title: form.title.trim(),
          content: form.content.trim()
        });
        wx.showToast({ title: '修改成功', icon: 'success' });
      } else {
        await post('/announcement/admin/create', {
          title: form.title.trim(),
          content: form.content.trim()
        });
        wx.showToast({ title: '发布成功', icon: 'success' });
      }
      this.setData({ showModal: false });
      await this.loadList();
    } catch (e) {}
    finally {
      this.setData({ submitting: false });
    }
  },

  // 删除
  onDelete(e) {
    const { id, title } = e.currentTarget.dataset;
    wx.showModal({
      title: '确认删除',
      content: `确定删除公告「${title}」吗？`,
      confirmColor: '#ff5252',
      success: async (res) => {
        if (res.confirm) {
          try {
            await post(`/announcement/admin/delete/${id}`, {});
            wx.showToast({ title: '删除成功', icon: 'success' });
            await this.loadList();
          } catch (e) {}
        }
      }
    });
  },

  // 格式化日期
  formatDate(dateStr) {
    if (!dateStr) return '';
    const d = new Date(dateStr);
    return `${d.getMonth()+1}/${d.getDate()} ${d.getHours()}:${String(d.getMinutes()).padStart(2,'0')}`;
  }
});
