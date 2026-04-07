const formatTime = date => {
  const year = date.getFullYear()
  const month = date.getMonth() + 1
  const day = date.getDate()
  const hour = date.getHours()
  const minute = date.getMinutes()
  const second = date.getSeconds()

  return `${[year, month, day].map(formatNumber).join('/')} ${[hour, minute, second].map(formatNumber).join(':')}`
}

const formatNumber = n => {
  n = n.toString()
  return n[1] ? n : `0${n}`
}

/**
 * 格式化日期字符串 "2024-01-01T09:00:00" => "2024-01-01 09:00"
 */
const formatDate = (dateStr) => {
  if (!dateStr) return '';
  const date = new Date(dateStr);
  const y = date.getFullYear();
  const m = formatNumber(date.getMonth() + 1);
  const d = formatNumber(date.getDate());
  const h = formatNumber(date.getHours());
  const min = formatNumber(date.getMinutes());
  return `${y}-${m}-${d} ${h}:${min}`;
};

/**
 * 格式化为日期 "2024-01-01"
 */
const formatDateOnly = (dateStr) => {
  if (!dateStr) return '';
  const date = new Date(dateStr);
  const y = date.getFullYear();
  const m = formatNumber(date.getMonth() + 1);
  const d = formatNumber(date.getDate());
  return `${y}-${m}-${d}`;
};

/**
 * 预约状态文字
 * 0=待审核 1=已通过 2=已拒绝 3=已取消 4=异常(待人工审核)
 * 注意：status=1且confirmTime不为空时显示为"已完成"
 */
const getReservationStatusText = (status, confirmTime) => {
  if (status === 1 && confirmTime) return '已完成';
  const map = { 0: '待审核', 1: '已通过', 2: '已拒绝', 3: '已取消', 4: '审核中' };
  return map[status] !== undefined ? map[status] : '未知';
};

/**
 * 预约状态样式类
 */
const getReservationStatusClass = (status, confirmTime) => {
  if (status === 1 && confirmTime) return 'completed';
  const map = { 0: 'pending', 1: 'passed', 2: 'rejected', 3: 'cancelled', 4: 'abnormal' };
  return map[status] || 'pending';
};

/**
 * 设备状态文字 (status字段: 1=正常 0=故障)
 */
const getDeviceStatusText = (status) => {
  return status === 1 ? '正常' : '故障';
};

/**
 * 角色文字
 * 0=普通用户 1=实验室管理员 2=超级管理员
 */
const getRoleText = (role) => {
  const map = { 0: '普通用户', 1: '实验室管理员', 2: '超级管理员' };
  return map[role] !== undefined ? map[role] : '未知';
};

/**
 * 将日期和时间拼接为ISO格式
 * @param {string} date - "2024-01-01"
 * @param {string} time - "09:00"
 * @returns {string} - "2024-01-01T09:00:00"
 */
const toISODateTime = (date, time) => {
  return `${date}T${time}:00`;
};

module.exports = {
  formatTime,
  formatDate,
  formatDateOnly,
  getReservationStatusText,
  getReservationStatusClass,
  getDeviceStatusText,
  getRoleText,
  toISODateTime
}
