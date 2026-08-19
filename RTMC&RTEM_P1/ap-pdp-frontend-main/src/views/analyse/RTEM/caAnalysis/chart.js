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
          return Number(value).toFixed(3)
        },
      },
      axisLine: { show: false }, // 隐藏 Y 轴线
    },
    series: [
      {
        type: 'bar',
        showSymbol: false,
        color: '#004EA8'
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
    },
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
      data: ['上顶栓压缩空气消耗', '其他设备压缩空气消耗', '锅平均消耗'],
      top: '10px',
    },
    yAxis: [{
      type: 'value',
      name: '总消耗(CF)',
      axisTick: {
        show: false, // 隐藏刻度线
      },
      interval: function(value) {
        return (value.max - value.min) / 6;
      },
      axisLabel: {
        formatter: function (value) {
          return Number(value).toFixed(1)
        },
      },
      
      axisLine: { show: false }, // 隐藏 Y 轴线
    },{
      type: 'value',
      name: '锅平均消耗(CF/锅)',
      axisTick: {
        show: false, // 隐藏刻度线
      },
      axisLabel: {
        formatter: function (value) {
          return Number(value).toFixed(1)
        },
      },
      axisLine: { show: false }, // 隐藏 Y 轴线
    }],
    series: [
      {
        type: 'bar',
        stack: '总量',
        color: '#004EA8',
        name: '上顶栓压缩空气消耗',
      },
      {
        type: 'bar',
        stack: '总量',
        color: '#ADCAEE',
        name: '其他设备压缩空气消耗',
      },
      {
        type: 'line',
        color: '#FEDB00',
        name: '锅平均消耗',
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
              <div>总消耗: ${params.data.totalEnergy}CF</div>
              <div>上顶栓消耗: ${params.data.totalCA}CF</div>
              <div>其他设备消耗: ${params.data.totalOther}CF</div>
              <div>总锅数: ${params.data.batchCount || 0}</div>
              <div>锅平均消耗: ${params.data.energyPerBatch || 0}CF</div>
            </div>
          `
        }else{
           return `
            <div>
              ${params.marker} 
              ${params.data.time}
            </div>
            <div>
              <div>总消耗: ${params.data.totalEnergy}CF</div>
              <div>上顶栓消耗: ${params.data.totalCA}CF</div>
              <div>其他设备消耗: ${params.data.totalOther}CF</div>
            </div>
          `
        }
       
      },
    },
  }
}

export default chartOption