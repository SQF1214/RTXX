<template>
	<div id="lineChart" class="chart_content" />
</template>

<script>
import moment from 'moment'
export default {
	name: 'ChartView',
  props: {
    basicInfo: {
      type: Object,
      default: () => ({})
    },

    alarmConfig: {
      type: Object,
      default: () => ({})
    },

    metricData: {
      type: Array,
      default: () => []
    }
  },

  data() {
    return {
      chartRef: null
    }
    
  },

  watch: {
    metricData: {
      handler(val) {
				if(val.length === 0) return
        this.initChart(val);
      },
      deep: true
    }
  },
  methods: {


		/**
		 * 根据不同采集点，返回不同配置
		 * @param dataPointId 采集点ID
		 * @param type 报警类型
		 */
		getConfig(dataPointId) {
			if (!dataPointId) {
				return { name: '值', unit: 'ph', min: 0 }
			}
			const id = String(dataPointId).toUpperCase()

			const METRIC_MAP = [
				{ keys: ['STEAM'], name: '蒸汽流量', unit: 't/min', min: 0 },
				{ keys: ['PRESSURE'], name: '压力值', unit: 'Bar', min: 0 },
				{ keys: ['-UNBALANCE'], name: '不平衡率', unit: '%', min: 0 },
				{ keys: ['-V', '-VA', '-VB', '-VC'], name: '电压值', unit: 'V', min: 0 },
				{ keys: ['-I', 'CURRENT'], name: '电流值', unit: 'A', min: 0 },
				{ keys: ['TEMP'], name: '温度', unit: '℃', min: 0 },
				{ keys: ['SKU'], name: '能耗', unit: 'Kwh', min: 0 },
				{ keys: ['SPEED'], name: '速度', unit: 'm/min', min: 0 },
				{ keys: ['OIL-FLOWRATE', 'OIL_FLOWRATE', 'OILFLOW'], name: '油速', unit: 'm³/h', min: 0 },
				{ keys: ['PH-'], name: 'PH值', unit: 'pH', min: 0 },
				{ keys: ['CA'], name: 'CA', unit: 'CF', min: 0 },
				{ keys: ['MOTOR'], name: '电机', unit: '', min: 0 }
			]

			for (const item of METRIC_MAP) {
				if (item.keys.some(k => id.includes(k))) {
					return { name: item.name, unit: item.unit, min: item.min }
				}
			}
			return { name: '值', unit: 'ph', min: 0 }
		},

		/**
		 * 数据处理，返回异常数据区域
		 * @param xData x轴数据
		 * @param waitData 待处理数据
		 * @param trend 比较方式
		 * @param warningThreshold 阈值
		 * @param warningStartThreshold 阈值下限
		 * @param warningEndThreshold 阈值上线
		 */
		getWarnArea(xData, waitData, trend, warningThreshold, warningStartThreshold, warningEndThreshold) {
			let markAreas = [];
			let inWarning = false;
			let startIndex = -1;

			// 定义判断函数，减少分支
			const judge = (y) => {
				if (trend === 'in') {
					return y > warningStartThreshold && y < warningEndThreshold;
				}
				if (trend === 'out') {
					return y < warningStartThreshold || y > warningEndThreshold;
				}
				switch (trend) {
					case '>': return y > warningThreshold;
					case '<': return y < warningThreshold;
					case '>=': return y >= warningThreshold;
					case '<=': return y <= warningThreshold;
					case '==': return y == warningThreshold;
					default: return false;
				}
			};

			waitData.forEach((y, index) => {
				const result = judge(y);
				if (result && !inWarning) {
					inWarning = true;
					startIndex = index;
				} else if (!result && inWarning) {
					inWarning = false;
					markAreas.push([
						{ xAxis: xData[startIndex] },
						{ xAxis: xData[index] },
					]);
				}
				// 处理最后一个点
				if (index === waitData.length - 1 && inWarning) {
					inWarning = false;
					markAreas.push([
						{ xAxis: xData[startIndex] },
						{ xAxis: xData[index] },
					]);
				}
			});
			return markAreas;
		},

		// 数据处理
		processChartData(data) {
			let dataX = [], data1 = [], data2 = [], data3 = [];
			data.forEach((item, index) => {
				item.forEach((it) => {
					if (index === 0) {
						dataX.push(moment(new Date(it.dateTime)).format('HH:mm:ss'));
						// sku能耗报警数据特殊处理
						if(it.potNumber){
							data1.push({
								value: Number(it.value),
								sku: it.sku,
								potNumber: it.potNumber
							})
						}else{
							data1.push(it.value?Number(it.value):0)
						}
					}
					if (index === 1){
						if(it.value) {
							data2.push(Number(it.value))
						}else{
							data2.push(0);
						}
					}
					if (index === 2) {
						if(it.value) {
							data3.push(Number(it.value))
						}else{
							data3.push(0);
						}
					}
				});
			});
			return { dataX, data1, data2, data3 };
		},

		// 获取最大值
		getValueMax(data){
			const max = Math.max(...data); // 获取数组中的最大值
			return max
		},

		// 阈值处理
		getThreshold(config, level, data) {
			const threshold = level == 1 ? config.threshold : config.threshold2;
			let max = 0
			if (threshold.includes('-')) {
				const [start, end] = threshold.split('-').map(Number);
				if(start > end){
					max = (start * 1.2).toFixed(1)
				}else{
					max = (end * 1.2).toFixed(1)
				}
				return { 
					threshold: 0,
					warningThreshold: 0, 
					warningThreshold2: 0, 
					warningStartThreshold: start, 
					warningEndThreshold: end, 
					max: max 
				};
			}
			// 阈值>最大值 || 阈值<最大值 
			const maxValue = this.getValueMax(data)
			if(Number(threshold) > Number(maxValue)){
				max = (Number(threshold) * 1.2).toFixed(1)
			}else{
				max = (Number(maxValue) * 1.2).toFixed(1)
			}
			return { 
				threshold: Number(threshold) || 0,
				warningThreshold: (config.threshold?Number(config.threshold):0), 
				warningThreshold2: (config.threshold2?Number(config.threshold2) : 0), 
				warningStartThreshold: 0,
				warningEndThreshold: 0,
				max: max 
			};
		},

		// 差值处理
		getDiffData(data1, data2) {
			return data1.map((v, idx) => (Math.abs(v - (data2[idx] || 0))));
		},

		// 区域标记
		getMarkAreas(config, xData, data1, data2, type, thresholds) {
			const trend = config.trend;
			const waitData = type === '011' ? data1 : data2;
			return this.getWarnArea(
				xData,
				waitData,
				trend,
				thresholds.threshold,
				thresholds.warningStartThreshold,
				thresholds.warningEndThreshold
			);
		},

    // 主流程
		initChart(data) {
			if(this.chartRef){
				this.chartRef.dispose()
			}
			this.chartRef = this.$echarts.init(document.getElementById('lineChart'));
			const configList = this.alarmConfig?.alarmConfigurationDetailsList || [];
			if (!configList.length) return;

			let xData = [], chartData1=[], chartData2=[], chartData3=[], 
					markAreas = [], 
					thresholds = { 
						threshold: 0, 
						warningThreshold: 0, 
						warningThreshold2: 0, 
						warningStartThreshold: 0, 
						warningEndThreshold: 0, 
						max: 0 
					}, skuAvg = 0, skuAvg10 = 0, skuAvg20 = 0;
			const showConfig = this.getConfig(configList[0].dataPointId);
			// SKU能耗报警特殊处理
			if(this.basicInfo.alarmName.includes('SKU')){
				const avg = this.basicInfo.alarms.filter(item => item.key === 'avgEnergy')
				skuAvg = avg[0].value
				if(configList[0]?.threshold){
					skuAvg10 = skuAvg * (1+configList[0].threshold/100)
				}
				if(configList[0]?.threshold2){
					skuAvg20 = skuAvg * (1+configList[0].threshold2/100)
				}
				thresholds.max = (Number(skuAvg) * 1.3).toFixed(1)
			}
			const { dataX, data1, data2, data3 } = this.processChartData(data);
			xData = dataX
			chartData1 = data1
			chartData2 = data2
			chartData3 = data3
			
			// 特殊处理差值
			if (['011', '021'].includes(this.alarmConfig.type)) {
				if (this.alarmConfig.type === '021') {
					chartData3 = this.getDiffData(data1, data2);
					if(data1.length != data2.length){
						chartData3 = chartData3.slice(0, Math.min(data1.length, data2.length))
					}
					chartData1 = chartData3;
					chartData2 = [];
					chartData3 = []; 
				}
				thresholds = this.getThreshold(configList[0], this.basicInfo.level, chartData1);
				markAreas = this.getMarkAreas(configList[0], xData, chartData1, chartData3, this.alarmConfig.type, thresholds);
			}

			// 特殊处理电压三项不平衡阈值线
			let threshold1 = 0, threshold2 = 0 ,threshold3 = 0, threshold4 = 0
			if (this.alarmConfig.type === '031' && configList.length > 2) {
				const baseLine = configList[0].baseLine
				const thresholds1 = configList[0].threshold
				const thresholds2 = configList[0].threshold2

				threshold1 = Number(baseLine) * (1 + Number(thresholds1))
				threshold2 = Number(baseLine) * (1 + Number(thresholds2))
				threshold3 = Number(baseLine) * (1 - Number(thresholds1))
				threshold4 = Number(baseLine) * (1 - Number(thresholds2))
			}
			
			const option = {
				grid: { left: '10%', top: '15%', right: '3%', bottom: '10', containLabel: true },
				tooltip: { 
					// trigger: 'item',
					trigger: 'axis',
					formatter: function (paramss) {
						const params = paramss[0]
						if(params?.data?.potNumber){
								return `
									<div>
										${params.marker} 
										${params.name}
									</div>
									<div>
										<div>SKU: ${params.data.sku}</div>
										<div>锅号: ${params.data.potNumber}</div>
										<div>能耗: ${params.data.value}kwh</div>
									</div>
								`
						}else{
							return `
									<div>
										${params.marker} 
										${params.name}
									</div>
									<div>
										<div>${params.seriesName}: ${params.value}</div>
									</div>
								`
						}
					},
				},
				xAxis: {
					type: 'category',
					data: xData,
					axisLabel: { autoInterval: true, textStyle: { color: '#828282' } },
					splitLine: { lineStyle: { color: '#FEFEFE' } },
					axisTick: { show: false },
					axisLine: { show: false }
				},
				yAxis: {
					type: 'value',
					name: `${showConfig?.name || ''}(${showConfig?.unit || ''})`,
					nameTextStyle: { color: '#333', fontSize: 14, align: 'center' },
					nameLocation: 'end',
					nameGap: 20,
					max: thresholds.max || null,
					axisTick: { show: false },
					axisLabel: { textStyle: { color: '#828282' }, padding: [0, 10, 0, 50] },
					min: showConfig?.min,
					axisLine: { show: false },
					splitLine: { lineStyle: { color: 'RGBA(183, 183, 183, 0.3)' } }
				},
				legend: {
					data: [this.alarmConfig.type === '021'?'差值': (configList[0]?.dataPointId || ''), this.alarmConfig.type === '021'?'': (configList[1]?.dataPointId || ''), configList[2]?.dataPointId || ''],
					top: '10px',
					right: '0px'
				},
				series: [
					{
						name: this.alarmConfig.type === '021'?'差值': (configList[0]?.dataPointId || ''),
						type: skuAvg>0?'bar':'line',
						data: chartData1,
						symbol: 'none',
						lineStyle: { color: '#004EA8' },
						itemStyle: { color: '#004EA8' },
						markLine: {
							silent: true,
							symbol: 'none',
							label: { show: false },
							data: [
								{ yAxis: skuAvg, lineStyle: { color: 'rgb(59, 184, 59)', type: 'dashed', width: skuAvg > 0 ? 2 : 0 } },
								{ yAxis: skuAvg10, lineStyle: { color: '#f5c764', type: 'dashed', width: skuAvg10 > 0 ? 2 : 0 } },
								{ yAxis: skuAvg20, lineStyle: { color: '#f13029', type: 'dashed', width: skuAvg20 > 0 ? 2 : 0 } },
								{ yAxis: thresholds.warningThreshold, lineStyle: { color: '#f5c764', type: 'dashed', width: thresholds.warningThreshold > 0 ? 2 : 0 } },
								{ yAxis: thresholds.warningThreshold2, lineStyle: { color: '#f13029', type: 'dashed', width: thresholds.warningThreshold2 > 0 ? 2 : 0 } },
								{ yAxis: thresholds.warningStartThreshold, lineStyle: { color: this.basicInfo.level=='1'?'#f5c764':'#f13029', type: 'dashed', width: thresholds.warningStartThreshold > 0 ? 2 : 0 } },
								{ yAxis: thresholds.warningEndThreshold, lineStyle: { color: this.basicInfo.level=='1'?'#f5c764':'#f13029', type: 'dashed', width: thresholds.warningEndThreshold > 0 ? 2 : 0 } },
								{ yAxis: threshold1, lineStyle: { color: '#f5c764', type: 'dashed', width: this.alarmConfig.type === '031' ? 2 : 0 } },
								{ yAxis: threshold2, lineStyle: { color: '#f13029', type: 'dashed', width: this.alarmConfig.type === '031' ? 2 : 0 } },
								{ yAxis: threshold3, lineStyle: { color: '#f5c764', type: 'dashed', width: this.alarmConfig.type === '031' ? 2 : 0 } },
								{ yAxis: threshold4, lineStyle: { color: '#f13029', type: 'dashed', width: this.alarmConfig.type === '031' ? 2 : 0 } }
							]
						},
						markArea: {
							silent: true,
							itemStyle: { color: 'rgba(255, 0, 0, 0.1)' },
							data: markAreas
						}
					},
					{
						name: configList[1]?.dataPointId || '',
						type: 'line',
						data: chartData2,
						symbol: 'none',
						lineStyle: { color: '#FEDB00' },
						itemStyle: { color: '#FEDB00' }
					},
					{
						name: configList[2]?.dataPointId || '差值',
						type: 'line',
						data: chartData3,
						symbol: 'none',
						lineStyle: { color: 'green' },
						itemStyle: { color: 'green' }
					}
				],
				dataZoom: [
					{
						show: true,
						startValue: 0,
						endValue: 1000,
						type: 'slider',
						maxValueSpan: 1000,
						handleSize: 0,
						height: '0',
						width: '0',
						left: '96%',
						right: 4,
						top: 5,
						bottom: 10,
						borderColor: 'transparent',
						fillerColor: '#dedfe0',
						backgroundColor: 'transparent',
						showDataShadow: false,
						showDetail: false,
						realtime: true,
						filterMode: 'filter',
						brushSelect: false
					},
					{
						type: 'inside',
						zoomOnMouseWheel: false,
						moveOnMouseMove: true,
						moveOnMouseWheel: true
					}
				]
			};
			this.chartRef.setOption(option);
			window.addEventListener('resize', this.chartRef.resize);
		},
  }
}
</script>
<style lang="scss" scope>

.chart_content {
  width: 100%;
  height: 100%;
}

</style>