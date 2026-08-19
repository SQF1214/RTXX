const chartOption = {
  'option1': {
    grid: {
      top: '60px',
      left: '20px',
      right: '20px',
      bottom: '20px',
      containLabel: true,
    },
    xAxis: {
      type: 'category',
      axisLabel: {
        interval: 0,
        formatter: function(value) {
          // 将空格替换为换行
          return value.replace(/\s+/g, '\n')
        }
      },
      axisTick: {
        show: false, // 隐藏刻度线
      },
      axisLine: { show: false }, // 隐藏 X 轴线
    },
    yAxis: {
      type: 'value',
      axisTick: {
        show: false, // 隐藏刻度线
      },
      axisLabel: {
        formatter: function (value) {
          return Number(value).toFixed(4)
        },
      },
      axisLine: { show: false }, // 隐藏 Y 轴线
    },
    series: [
      {
        type: 'bar',
        showSymbol: false
      }
    ],
    tooltip: {
      trigger: 'axis',
      axisPointer: {
        type: 'cross',
        label: {
          backgroundColor: '#6a7985'
        }
      }
    }
  },
  'option2': {
    grid: {
      top: '60px',
      left: '20px',
      right: '20px',
      bottom: '20px',
      containLabel: true,
    },
    xAxis: {
      type: 'category',
      axisLabel: {
        interval: 0,
        formatter: function(value) {
          // 将空格替换为换行
          return value.replace(/\s+/g, '\n')
        }
      },
      axisTick: {
        show: false, // 隐藏刻度线
      },
      axisLine: { show: false }, // 隐藏 X 轴线
    },
     legend: {
      data: ['蒸汽消耗', '锅平均蒸汽消耗'],
      top: '10px',
    },
    yAxis: [{
      type: 'value',
      name: '4号密炼机蒸汽消耗(吨)',
      axisTick: {
        show: false, // 隐藏刻度线
      },
      axisLabel: {
        formatter: function (value) {
          return Number(value).toFixed(4)
        },
      },
      interval: (value) => value.max / 6,
      axisLine: { show: false }, // 隐藏 Y 轴线
    },
    {
      type: 'value',
      name: '锅平均蒸汽消耗(吨/锅)',
      axisTick: {
        show: false, // 隐藏刻度线
      },
      axisLabel: {
        formatter: function (value) {
          return Number(value).toFixed(4)
        },
      },
      axisLine: { show: false }, // 隐藏 Y 轴线
    }],
    series: [
      {
        type: 'bar',
        color: '#004EA8',
        name: '蒸汽消耗'
      },
      {
        type: 'line',
        color: '#FEDB00',
        yAxisIndex: 1,
        name: '锅平均蒸汽消耗'
      },
    ],
    tooltip: {
      trigger: 'item', // 改为item触发
      formatter: function (params) {
        return `
            <div>
              ${params.marker} 
              ${params.data.time}
            </div>
            <div>
              <div>总消耗: ${params.data.totalEnergy}吨</div>
              <div>总锅数: ${params.data.batchCount}</div>
              <div>锅平均消耗: ${params.data.energyPerBatch}吨</div>
            </div>
          `
      },
    },
  }
}

export default chartOption