import moment from 'moment'

// /​**​
//  * 计算两个日期的精确时间差（天、小时、分钟、秒）
//  * @param {Date|string} date1 - 起始日期（Date对象或有效日期字符串）
//  * @param {Date|string} date2 - 结束日期（Date对象或有效日期字符串）
//  * @returns {string} 格式化后的时间差字符串（如 "2天 5小时 30分钟 15秒"）
//  */
export function getTimeDifference(date1, date2) {
  try {
    // 1. 转换为Date对象并验证有效性 [2,5](@ref)
    const start = new Date(date1);
    const end = new Date(date2);
    if (isNaN(start) || isNaN(end)) throw new Error("无效的日期格式");

    // 2. 计算毫秒差（取绝对值确保正数）[2,7](@ref)
    const diffMs = Math.abs(end - start);

    // 3. 逐级分解时间单位 [2,5,8](@ref)
    const seconds = Math.floor(diffMs / 1000);
    const days = Math.floor(seconds / 86400);         // 1天=86400秒
    const hours = Math.floor(seconds / 3600) % 24;   // 剩余小时数
    const minutes = Math.floor(seconds / 60) % 60;   // 剩余分钟数
    const remainingSeconds = seconds % 60;           // 剩余秒数

    // 4. 拼接结果（按需显示单位）
    let result = [];
    if (days > 0) result.push(`${days}天`);
    if (hours > 0) result.push(`${hours}小时`);
    if (minutes > 0) result.push(`${minutes}分钟`);
    if (remainingSeconds > 0 || result.length === 0) {
      result.push(`${remainingSeconds}秒`);
    }

    return result.join(" ");
  } catch (error) {
    console.error("日期计算错误:", error.message);
    return "计算失败，请检查日期格式";
  }
}

/**
 * Parse the time to string
 * @param {(Object|string|number)} time
 * @param {string} cFormat
 * @returns {string | null}
 */
export function parseTime(time, cFormat) {
  if (arguments.length === 0) {
    return null
  }
  const format = cFormat || '{y}-{m}-{d} {h}:{i}:{s}'
  let date
  if (typeof time === 'object') {
    date = time
  } else {
    if ((typeof time === 'string') && (/^[0-9]+$/.test(time))) {
      time = parseInt(time)
    }
    if ((typeof time === 'number') && (time.toString().length === 10)) {
      time = time * 1000
    }
    date = new Date(time)
  }
  const formatObj = {
    y: date.getFullYear(),
    m: date.getMonth() + 1,
    d: date.getDate(),
    h: date.getHours(),
    i: date.getMinutes(),
    s: date.getSeconds(),
    a: date.getDay()
  }
  const time_str = format.replace(/{([ymdhisa])+}/g, (result, key) => {
    const value = formatObj[key]
    // Note: getDay() returns 0 on Sunday
    if (key === 'a') { return ['日', '一', '二', '三', '四', '五', '六'][value] }
    return value.toString().padStart(2, '0')
  })
  return time_str
}

/**
 * @param {number} time
 * @param {string} option
 * @returns {string}
 */
export function formatTime(time, option) {
  if (('' + time).length === 10) {
    time = parseInt(time) * 1000
  } else {
    time = +time
  }
  const d = new Date(time)
  const now = Date.now()

  const diff = (now - d) / 1000

  if (diff < 30) {
    return '刚刚'
  } else if (diff < 3600) {
    // less 1 hour
    return Math.ceil(diff / 60) + '分钟前'
  } else if (diff < 3600 * 24) {
    return Math.ceil(diff / 3600) + '小时前'
  } else if (diff < 3600 * 24 * 2) {
    return '1天前'
  }
  if (option) {
    return parseTime(time, option)
  } else {
    return (
      d.getMonth() +
      1 +
      '月' +
      d.getDate() +
      '日' +
      d.getHours() +
      '时' +
      d.getMinutes() +
      '分'
    )
  }
}
export function formatDate(row, column, cellValue, index) {
  let date
  if (column === undefined) {
    date = row
  } else {
    date = row[column.property]
  }
  if (date === undefined || date === null) {
    return ''
  }
  return moment(new Date(date)).format('YYYY-MM-DD HH:mm:ss')
}

/**
 * @param {string} url
 * @returns {Object}
 */
export function param2Obj(url) {
  const search = url.split('?')[1]
  if (!search) {
    return {}
  }
  return JSON.parse(
    '{"' +
    decodeURIComponent(search)
      .replace(/"/g, '\\"')
      .replace(/&/g, '","')
      .replace(/=/g, '":"')
      .replace(/\+/g, ' ') +
    '"}'
  )
}
/**
 * @param {Object} source
 * @param {String} id
 * @param {String} parentId
 * @param {String} children
 * @returns {Object}
 */
export function treeData(source, id, parentId, children) {
  const cloneData = JSON.parse(JSON.stringify(source)) // 对源数据深度克隆
  return cloneData.filter(father => {
    const branchArr = cloneData.filter(child => father[id] === child[parentId]) // 返回每一项的子级数组
    if (branchArr.length > 0) {
      father[children] = branchArr;
    } // 如果存在子级，则给父级添加一个children属性，并赋值
    return father[parentId] === 0// 返回第一层 如果第一层不是parentId=0，请自行修改
  })
}

/**
 * @param {Object} source
 * @param {String} id
 * @param {String} parentId
 * @param {String} children
 * @returns {Object}
 */
export function treeDataStringId(source, id, parentId, children) {
  const cloneData = JSON.parse(JSON.stringify(source)) // 对源数据深度克隆
  return cloneData.filter(father => {
    const branchArr = cloneData.filter(child => father[id] === child[parentId]) // 返回每一项的子级数组
    if (branchArr.length > 0) {
      father[children] = branchArr;
    } // 如果存在子级，则给父级添加一个children属性，并赋值
    return father[parentId] === '0'// 返回第一层 如果第一层不是parentId=0，请自行修改
  })
}

/**
 * @param {Object} source
 * @param {String} id
 * @param {String} parentId
 * @param {String} children
 * @returns {Object}
 * 特殊定制，没有0的根节点,从第二级开始，固定1,2,3
 */
export function treeDataStringIdDiy(source, id, parentId, children) {
  const cloneData = JSON.parse(JSON.stringify(source)) // 对源数据深度克隆
  return cloneData.filter(father => {
    const branchArr = cloneData.filter(child => father[id] === child[parentId]) // 返回每一项的子级数组
    if (branchArr.length > 0) {
      father[children] = branchArr;
    }// 如果存在子级，则给父级添加一个children属性，并赋值
    return father[parentId] == 1 || father[parentId] == 2 || father[parentId] == 3// 返回第一层 如果第一层不是parentId=0，请自行修改
  })
}

/**
 * @param {Function} func
 * @param {number} wait
 * @param {boolean} immediate
 * @return {*}
 */
export function debounce(func, wait, immediate) {
  let timeout, args, context, timestamp, result

  const later = function () {
    // 据上一次触发时间间隔
    const last = +new Date() - timestamp

    // 上次被包装函数被调用时间间隔 last 小于设定时间间隔 wait
    if (last < wait && last > 0) {
      timeout = setTimeout(later, wait - last)
    } else {
      timeout = null
      // 如果设定为immediate===true，因为开始边界已经调用过了此处无需调用
      if (!immediate) {
        result = func.apply(context, args)
        if (!timeout) context = args = null
      }
    }
  }
  return function (...args) {
    context = this
    timestamp = +new Date()
    const callNow = immediate && !timeout
    // 如果延时不存在，重新设定延时
    if (!timeout) timeout = setTimeout(later, wait)
    if (callNow) {
      result = func.apply(context, args)
      context = args = null
    }

    return result
  }
}

/** 小数防止计算精度缺失方法
 * @param {number} num1
 * @param {number} num2
 * @param {string} calcStr  +-*\/
 * @return {*}
 */
export function calcFloat(num1, num2, calcStr) {
  let str1 // 转换为字符串的数字
  let str2
  let ws1 = 0; let // ws1，ws2 用来存储传入的num的小数点后的数字的位数
    ws2 = 0; let // 赋默认值，解决当整数和小数运算时倍数计算错误导致的结果误差
      bigger; let // bigger和smaller用于加，减，除法找出小的那个数字，给后面补0，解决位数不对从而造成的计算错误的问题；乘法需要将结果除两个数字的倍数之和
        smaller; let // 例如：加减除法中1.001 + 2.03 ，如果不给2.03进行补0，最后会变成1001+203，数字错位导致结果错误；乘法中1.12*1.1会放大为112*11，所以结果需要除以1000才会是正确的结果，112*11/1000=1.232
          zeroCount // 需要补充0的个数
  let isExistDot1 // 传入的数字是否存在小数点
  let isExistDot2
  let sum
  let beishu = 1
  // 将数字转换为字符串
  str1 = num1.toString()
  str2 = num2.toString()
  // 是否存在小数点（判断需要计算的数字是不是包含小数）
  isExistDot1 = str1.indexOf('.') != -1
  isExistDot2 = str2.indexOf('.') != -1
  // 取小数点后面的位数
  if (isExistDot1) {
    ws1 = str1.split('.')[1].length
  }

  if (isExistDot2) {
    ws2 = str2.split('.')[1].length
  }
  // 如ws1 和 ws2 无默认值，如果num1 或 num2 不是小数的话则 ws1 或 ws2 的值将为 undefined
  // bigger 和 smaller 的值会和预期不符
  bigger = ws1 > ws2 ? ws1 : ws2
  smaller = ws1 < ws2 ? ws1 : ws2

  switch (calcStr) {
    // 加减法找出小的那个数字，给后面补0，解决位数不对从而造成的计算错误的问题
    // 例如：1.001 + 2.03 ，如果不给2.03进行补0，最后会变成1001+203，数字错位导致结果错误
    case '+':
    case '-':
    case '/':
      zeroCount = bigger - smaller
      for (let i = 0; i < zeroCount; i++) {
        if (ws1 == smaller) {
          str1 += '0'
        } else {
          str2 += '0'
        }
      }
      break
    case '*':
      // 乘法需要将结果除两个数字的倍数之和
      bigger = bigger + smaller
      break
    default:
      return '暂不支持的计算类型，现已支持的有加法、减法、乘法、除法'
  }

  // 去除数字中的小数点
  str1 = str1.replace('.', '')
  str2 = str2.replace('.', '')

  // 计算倍数，例如：1.001小数点后有三位，则需要乘 1000 变成 1001，变成整数后精度丢失问题则不会存在
  for (let i = 0; i < bigger; i++) {
    beishu *= 10
  }
  num1 = parseInt(str1)
  num2 = parseInt(str2)
  // 进行最终计算并除相应倍数
  switch (calcStr) {
    case '+':
      sum = (num1 + num2) / beishu
      break
    case '-':
      sum = (num1 - num2) / beishu
      break
    case '*':
      sum = (num1 * num2) / beishu
      break
    case '/':
      sum = num1 / num2
      /* 除数与被除数同时放大一定倍数，不影响结果，
  所以对数字进行放大对应倍数并进行补0操作后不用另对倍数做处理 */
      break
    default:
      return '暂不支持的计算类型，现已支持的有加法、减法、乘法、除法'
  }

  return sum
}

/**
 * This is just a simple version of deep copy
 * Has a lot of edge cases bug
 * If you want to use a perfect deep copy, use lodash's _.cloneDeep
 * @param {Object} source
 * @returns {Object}
 */
export function deepClone(source) {
  if (!source && typeof source !== 'object') {
    throw new Error('error arguments', 'deepClone')
  }
  const targetObj = source.constructor === Array ? [] : {}
  Object.keys(source).forEach(keys => {
    if (source[keys] && typeof source[keys] === 'object') {
      targetObj[keys] = deepClone(source[keys])
    } else {
      targetObj[keys] = source[keys]
    }
  })
  return targetObj
}
