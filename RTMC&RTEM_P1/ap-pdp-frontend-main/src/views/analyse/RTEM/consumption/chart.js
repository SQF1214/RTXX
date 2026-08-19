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
      // min: (value) => value.min / 1.2,
      axisTick: {
        show: false, // 隐藏刻度线
      },
      axisLabel: {
        formatter: function (value) {
          return Number(value).toFixed(1)
        },
      },
      axisLine: { show: false }, // 隐藏 Y 轴线
    },
    series: [
      {
        type: 'bar',
        color: '#004EA8'
      }
    ],
    tooltip: {
      trigger: 'item',
      formatter: function (params) {
        return `
              <div>
                ${params.marker} 
                能耗:
              </div>
              <div>
                <div>能耗: ${params.data.value}kwh</div>
                <div>时间: ${params.data.time}</div>
              </div>
            `
      },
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
      data: ['主电机能耗', '其他设备能耗', '锅平均能耗'],
      top: '10px',
    },
    yAxis: [
      {
        type: 'value',
        name: '总能耗(kwh)',
        axisTick: {
          show: false, // 隐藏刻度线
        },
        axisLabel: {
          formatter: function (value) {
            return Number(value).toFixed(1)
          },
        },
        interval: (value) => value.max / 6,
        axisLine: { show: false }, // 隐藏 Y 轴线
      },
      {
        type: 'value',
        name: '锅平均能耗(kwh)',
        axisTick: {
          show: false, // 隐藏刻度线
        },
        axisLabel: {
          formatter: function (value) {
            return Number(value).toFixed(1)
          },
        },
        axisLine: { show: false }, // 隐藏 Y 轴线
      },

    ],
    series: [
      {
        type: 'bar',
        stack: '总量',
        color: '#004EA8',
        name: '主电机能耗',
      },
      {
        type: 'bar',
        stack: '总量',
        color: '#ADCAEE',
        name: '其他设备能耗',
      },
      {
        type: 'line',
        color: '#FEDB00',
        name: '锅平均能耗',
        yAxisIndex: 1,
      },
    ],
    tooltip: {
      trigger: 'item', // 改为item触发
      formatter: function (params) {
        if(params.data.batchCount && params.data.energyPerBatch){
          return `
            <div>
              ${params.marker} 
              ${params.data.time}
            </div>
            <div>
              <div>总能耗: ${params.data.totalEnergy}kwh</div>
              <div>主电机能耗: ${params.data.totalEnergy402}kwh</div>
              <div>其他设备能耗: ${params.data.totalEnergy401}kwh</div>
              <div>总锅数: ${params.data.batchCount || 0}</div>
              <div>锅平均能耗: ${params.data.energyPerBatch || 0}kwh</div>
            </div>
          `
        }else{
          return `
            <div>
              ${params.marker} 
              ${params.data.time}
            </div>
            <div>
              <div>总能耗: ${params.data.totalEnergy}kwh</div>
              <div>主电机能耗: ${params.data.totalEnergy402}kwh</div>
              <div>其他设备能耗: ${params.data.totalEnergy401}kwh</div>
            </div>
          `
        }
        
      },
    },
  }
}


export default chartOption