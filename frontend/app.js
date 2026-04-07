// app.js
App({
  onLaunch() {
    // 检查登录状态
    const userId = wx.getStorageSync('userId');
    const userRole = wx.getStorageSync('userRole');
    if (userId) {
      this.globalData.userId = userId;
      this.globalData.userRole = userRole || 0;
    }
  },
  globalData: {
    userId: null,
    userRole: 0,  // 0=普通用户 1=实验室管理员 2=超级管理员
    userInfo: null
  }
})

