/**
 * @param {string} path
 * @returns {Boolean}
 */
export function isExternal(path) {
  return /^(https?:|mailto:|tel:)/.test(path)
}

/**
 * @param {string} str
 * @returns {Boolean}
 */
export function validUsername(str) {
  const valid_map = ['admin', 'editor', 'test']
  return valid_map.indexOf(str.trim()) >= 0
}


// 日期时间不为空校验
const validateDateTime = (rule, value, callback) => {
  if (!value) {
    callback(new Error('日期时间不能为空'))
  }
  callback()
}

// 手机号校验
const validatePhone = (rule, value, callback) => {
  if (!value) {
    callback(new Error('电话不能为空！'));
  }
  //使用正则表达式进行验证手机号码
  if (!/^1[3456789]\d{9}$/.test(value)) {
    callback(new Error('请填写正确的号码！'));
  }
  callback()
};

// 仅支持字母、数字、横线组合，且不能以横线开头/结尾
const validateSensorId = (rule, value, callback) => {
  // 验证规则：字母/数字/横线组合，不以横线开头/结尾，无连续横线
  const regex = /^[a-zA-Z0-9](?:[a-zA-Z0-9-]*[a-zA-Z0-9])?$/;

  if (!value) {
    return callback(new Error('传感器ID不能为空'));
  }
  if (!regex.test(value)) {
    callback(new Error('格式错误：仅支持字母、数字、横线组合，且不能以横线开头/结尾'));
  } else {
    callback();
  }
}

/**
 * input输入框数字格式化
 * 1. 只允许输入数字和小数点
 * 2. 只允许一个小数点
 * 3. 禁止负数
 * 4. 如果输入以小数点开头，则自动补全为0.
 * @param {*} val 需要格式化的数字
 * @returns 
 */
const validateNumber = (val) => {
  // 去除非数字和小数点
  val = val.replace(/[^\d.]/g, '');
  // 只保留第一个小数点
  val = val.replace(/\.{2,}/g, '.');
  val = val.replace('.', '#').replace(/\./g, '').replace('#', '.');
  // 去除首位小数点
  if (val.startsWith('.')) val = '0' + val;
  // 禁止负数和多余小数点
  if (!/^(0|[1-9]\d*)(\.\d*)?$/.test(val)) return '';
  return val;
}

/**
 * input输入框数字格式化
 * 1. 只允许输入正整数
 * @param {*} val 需要格式化的数字
 * @returns 
 */
const validateNumber1 = (val) => {
  val = val.replace(/[^\d]/g, '');
  if (!/^[1-9]\d*$/.test(val)) return '';
  return val;
}

/**
 * input输入框数字格式化
 * 1. 只允许输入整数
 * @param {*} val 需要格式化的数字
 * @returns 
 */
const validateNumber0 = (val) => {
  val = val.replace(/[^\d]/g, '');
  if (!/^[0-9]\d*$/.test(val)) return '';
  return val;
}

export {
  validateDateTime,
  validatePhone,
  validateSensorId,
  validateNumber,
  validateNumber1,
  validateNumber0
}