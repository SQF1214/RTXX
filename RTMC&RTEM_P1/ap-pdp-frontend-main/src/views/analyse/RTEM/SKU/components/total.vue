<template>
	<div class="index">
		<!-- 查询 -->
		<div class="query form-flex form-wrap gap-4 items-center">
			<el-form :inline="true" :model="query" class="demo-form-inline">
				<el-form-item label="日期">
					<el-date-picker :clearable="false" v-model="query.timeRange" type="datetimerange" format="yyyy-MM-dd HH:mm:ss" value-format="yyyy-MM-dd HH:mm:ss" range-separator="至" start-placeholder="开始时间" end-placeholder="结束时间" @change="changeTime" :picker-options="pickerOptions" />
				</el-form-item>
				<el-form-item label="选择SKU">
					<el-select style="width: 250px;" clearable v-model="query.sku" placeholder="请选择SKU名称" @change="getData" filterable>
						<el-option v-for="item in query.skuOptions" :key="item" :label="item" :value="item">
						</el-option>
					</el-select>
				</el-form-item>
				<el-form-item class="btn-box">
					<el-button class="query-btn" :disabled="!query.timeRange || query.timeRange.length ==0" type="primary" icon="el-icon-export" @click="exportData()">导出</el-button>
					<el-button class="query-btn" :disabled="!query.timeRange || query.timeRange.length ==0" type="primary" icon="el-icon-refresh" @click="search()">刷新</el-button>
				</el-form-item>
			</el-form>
		</div>
		<div class="valueBox">
			<div class="contain">
				<div class="box">
					<div class="label">总锅数</div>
					<div class="val" style="color:#004EA8">{{ tableData.totalBatches }}</div>
				</div>
			</div>
			<div class="contain" style="cursor: pointer;" @click="toMaxOrMin('max')">
				<div class="box">
					<div class="label">最大能耗</div>
					<div class="val">{{ tableData.maxEnergyConsumption.toFixed(1) }}<span class="unit">kwh</span></div>
				</div>
			</div>
			<div class="contain" style="cursor: pointer;" @click="toMaxOrMin('min')">
				<div class="box">
					<div class="label">最小能耗</div>
					<div class="val">{{ tableData.minEnergyConsumption.toFixed(1) }}<span class="unit">kwh</span></div>
				</div>
			</div>
			<div class="contain">
				<div class="box">
					<div class="label">平均能耗</div>
					<div class="val">{{ tableData.avgEnergyConsumption.toFixed(1) }}<span class="unit">kwh</span></div>
				</div>
			</div>
			<!-- <div class="contain">
				<div class="box">
					<div class="label">2σ值</div>
					<div class="val">{{ tableData.energyVarianceTimesTwo.toFixed(3)}}<span class="unit">kwh</span></div>
				</div>
			</div> -->
		</div>
		<div class="head_echart" v-loading="dataLoading">
			<div ref="chart" class="chart_content" v-if="barData.length>0" />
			<h3 class="nodata" v-else>无数据</h3>
			<div class="right" v-if="barData.length>0">
				<div class="item">换SKU第一锅</div>
				<div class="item">最大能耗</div>
				<div class="item">最小能耗</div>
			</div>
		</div>
	</div>
</template>

<script>
import { getSkuList, getSkuAnalysis, getSkuAvg } from '@/api/analyse/index.js'
import { mapGetters } from 'vuex'
import { exportExecl } from '@/utils/export.js'

export default {
	name: 'Total',
	components: {},
	data() {
		return {
			pickerOptions: {
        onPick: ({ minDate, maxDate }) => {
          // 记录首次选择的日期
          this.minDate = minDate;
					this.maxDate = maxDate;
        },
        disabledDate: (time) => {
          if (!this.minDate || (this.minDate && this.maxDate)) return false;
          const minTime = this.minDate.getTime();
          const maxValidTime = minTime + 29 * 24 * 60 * 60 * 1000; // 开始日期+29天（共7天）
					const minValidTime = minTime - 29 * 24 * 60 * 60 * 1000; // 开始日期+29天（共7天）
          // 禁用：早于开始日期 或 晚于开始日期+6天
          return time.getTime() < minValidTime || time.getTime() > maxValidTime;
        }
      },
			chartRef: null,
			query: {
				timeRange: [new Date(new Date(new Date().getTime() - 7 * 24 * 60 * 60 * 1000).setHours(0, 0, 0, 0)), new Date(new Date().setHours(23, 59, 59, 999))],
				type: '1',
				typeList: [{
					name: '全部',
					id: '1',
				},{
					name: '单选SKU',
					id: '2',
				}],
				// },{
				// 	name: '换SKU',
				// 	id: '3',
				// }],
				sku: '',
				skuOptions: [],
			},
			tableData: {
				totalBatches: 0,
				avgEnergyConsumption: 0,
				energyVarianceTimesTwo: 0,
				maxEnergyConsumption: 0,
				minEnergyConsumption: 0
			},
			barData: [],
			dataLoading: false,
			currentType: '全部',
			barBg: require('@/assets/analyse/barBg.png')
		}
	},

	computed: {
    ...mapGetters([
      'lan'
    ])
  },

	mounted() {
		this.getSku()
	},

	methods: {

		exportData(){
			let startTime = new Date(this.query.timeRange[0])
			let endTime = new Date(this.query.timeRange[1])
			startTime.setUTCHours(startTime.getUTCHours(), startTime.getUTCMinutes(), startTime.getUTCSeconds(), 0)
			endTime.setUTCHours(endTime.getUTCHours(), endTime.getUTCMinutes(), endTime.getUTCSeconds(), 0)
			exportExecl(
        {
					startTime: startTime,
					endTime: endTime,
					compoundName: this.query.sku
				},
        `/device/export/sku-energy-analysis/data`,
        `sku每锅能耗数据`,
        'post'
      )
		},

		back(){
      this.$router.push('/analyse/RTEM')
    },

		getSku(){
			let startTime = new Date(this.query.timeRange[0])
			let endTime = new Date(this.query.timeRange[1])
			startTime.setUTCHours(startTime.getUTCHours(), startTime.getUTCMinutes(), startTime.getUTCSeconds(), 0)
			endTime.setUTCHours(endTime.getUTCHours(), endTime.getUTCMinutes(), endTime.getUTCSeconds(), 0)
			getSkuList({
				startTime: startTime,
				endTime: endTime
			}).then(res=>{
				this.query.skuOptions = res.data
				this.getData()
			})
		},

		getData(){
			this.dataLoading = true
			let startTime = new Date(this.query.timeRange[0])
			let endTime = new Date(this.query.timeRange[1])
			startTime.setUTCHours(startTime.getUTCHours(), startTime.getUTCMinutes(), startTime.getUTCSeconds(), 0)
			endTime.setUTCHours(endTime.getUTCHours(), endTime.getUTCMinutes(), endTime.getUTCSeconds(), 0)
			getSkuAnalysis({
				startTime: startTime,
				endTime: endTime,
				compoundName: this.query.sku
			}).then(res=>{
				this.barData = res.data.lineChartData
				setTimeout(() => {
					this.dataLoading = false
					if(this.barData.length>0){
            this.initChart()
          }
					this.tableData = {
						totalBatches: typeof(res.data.metricsData.totalBatches)==='number'?res.data.metricsData.totalBatches:0,
						avgEnergyConsumption: typeof(res.data.metricsData.avgEnergyConsumption)==='number'?res.data.metricsData.avgEnergyConsumption:0,
						energyVarianceTimesTwo: typeof(res.data.metricsData.energyVarianceTimesTwo)==='number'?res.data.metricsData.energyVarianceTimesTwo:0,
						maxEnergyConsumption: typeof(res.data.metricsData.maxEnergyConsumption)==='number'?res.data.metricsData.maxEnergyConsumption:0,
						minEnergyConsumption: typeof(res.data.metricsData.minEnergyConsumption)==='number'?res.data.metricsData.minEnergyConsumption:0
					}
				}, 1000)
				
			}).catch(err=>{
				this.dataLoading = false
			})
		},

		// 生成禁用范围数组
		range(start, end) {
			return Array.from({ length: end - start + 1 }, (_, i) => i + start)
		},
		changeTime(time) {
			this.query.timeRange = time
			if(!this.query.timeRange || this.query.timeRange.length ==0 || !this.query.timeRange[0] || !this.query.timeRange[0]){
				this.$message.warning('起止时间必选！')
				return
			}
			this.query.timeRange[1] = this.query.timeRange[1].replace('00:00:00', '23:59:59')
			this.query.sku = null
			this.getSku()
			// this.getData()
		},
		search() {
			if(!this.query.timeRange || this.query.timeRange.length ==0 || !this.query.timeRange[0] || !this.query.timeRange[0]){
				this.$message.warning('起止时间必选！')
				return
			}
			this.getData()
		},

		initBarData(){
			const data = []
			let prevData = {}
			this.barData.forEach((item, index)=>{
				// todo 判断是否有上一锅，如果正好切换SKU，记录第一锅标记
				let isFirst = false
				if(prevData && prevData.sku !== item.sku){
					isFirst = true
				}
				data.push({
					index: index,
					value: item.energy.toFixed(1),
					time: item.time,
					sort: item.batchNum,
					isFirst: isFirst,
					runNum: item.runNum,
					sku: item.sku
				})
				prevData = item
			})
			return data
		},

		initX(){
			const data = []
			this.barData.forEach((item, index)=>{
				data.push(index+1)
			})
			return data
		},

	  createStripePattern(color) {
			const canvas = document.createElement('canvas');
			canvas.width = 10;
			canvas.height = 10;
			const ctx = canvas.getContext('2d');

			// 背景
			ctx.fillStyle = color;
			ctx.fillRect(0, 0, 10, 10);

			// 斜线颜色
			ctx.strokeStyle = '#FFFFFF';
			ctx.lineWidth = 2;
			ctx.beginPath();
			ctx.moveTo(0, 10);
			ctx.lineTo(10, 0);
			ctx.stroke();

			return canvas;
		},

		toMaxOrMin(type){

			const barChartData = this.initBarData()
			let targetValue
			if(type=='max'){
				targetValue = this.tableData.maxEnergyConsumption.toFixed(1)
			}else{
				targetValue = this.tableData.minEnergyConsumption.toFixed(1)
			}
			const maxIndex = barChartData.findIndex(item => item.value == targetValue)
			if (maxIndex > -1) {
				// 跳到最大能耗数据
				this.chartRef.dispatchAction({
					type: 'dataZoom',
					startValue: maxIndex,
					endValue: maxIndex + 30 // 保持一页显示30条
				})
			}

		},

		async initTrendData(){
			const { data } = await getSkuAvg(this.query.sku)
			const energy = data?.energy || 0
			if(!energy){
				return {
					trend1: 0,
					trend2: 0
				}
			}
			if(energy > 0 || Number(energy) > 0){
				return {
					trend1: (Number(energy) * 1.1).toFixed(1),
					trend2: (Number(energy) * 1.2).toFixed(1)
				}
			}
		},

		initChart() {
			const textureImg = new Image();
			textureImg.src = this.bgBar;
			this.$nextTick(async () => {
				if(this.chartRef){
					this.chartRef.dispose()
				}
				const chartDom = this.$refs.chart
				this.chartRef = this.$echarts.init(chartDom)
				const barChartData = this.initBarData()
				const xAxisData = this.initX()
				let trendData = {
					trend1: 0,
					trend2: 0
				}
				if(this.query.sku){
					const data = await this.initTrendData()
					console.log('initTrendData:', data)
					trendData = data
				}
				console.log('initchart trendData:', trendData)
				const option = {
					grid: {
						top: '60px',
						left: '20px',
						right: '20px',
						bottom: '20px',
						containLabel: true,
					},
					xAxis: {
						type: 'category',
						data: xAxisData,
						axisLabel: {
							interval: 0
						},
						axisTick: {
							show: false, // 隐藏刻度线
						},
						axisLine: { show: false }, // 隐藏 X 轴线
					},
					yAxis: {
						type: 'value',
						name: 'SKU每锅能耗(kwh)',
						nameTextStyle: {
							padding:[0,0,0,this.lan==='en'?180:30]
						},
						max: (value) => value.max * 1.2,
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
							name: '投料排料时间',
							type: 'bar',
							data: barChartData,
							itemStyle: {
								// 使用函数设置不同柱子的样式
								color: (params) => {
									if((this.tableData.maxEnergyConsumption.toFixed(1)) == params.data.value){
										return '#FEDB00'
									}else if((this.tableData.minEnergyConsumption).toFixed(1) == params.data.value){
										return '#8DC63F'
									}else if (params.data.isFirst) {
										return {
											image: this.createStripePattern('#004EA8'),
											repeat: 'repeat'
										}
									}else{
										return '#004EA8'
									}
								}
							},
							markLine: {
								silent: true,
								symbol: 'none', // 隐藏箭头
								label: { show: false }, // 隐藏标签
								data: [
									// 自定义水平线（Y轴位置）
									{
										yAxis: trendData.trend1 || 0,
										lineStyle: {
											color: '#f5c764', // 自定义标注线颜色
											type: 'dashed', // 线型（solid/dashed/dotted）
											width: trendData.trend1>0?2:0,
										},
									},
									{
										yAxis: trendData.trend2 || 0,
										lineStyle: {
											color: '#f13029', // 自定义标注线颜色
											type: 'dashed', // 线型（solid/dashed/dotted）
											width: trendData.trend2>0?2:0,
										},
									},
								],
							},
							barWidth: '25',
						}
					],
					tooltip: {
						trigger: 'item',
						formatter: function (params) {
							return `
										<div>
											${params.marker} 
											${params.data.sku}
										</div>
										<div>
											<div>批次号: ${params.data.runNum}-${params.data.sort}</div>
											<div>能耗: ${params.data.value}kwh</div>
											<div>时间: ${params.data.time}</div>
										</div>
									`
						},
					},
					dataZoom: [
						{
							show: true,
							startValue: 0, // 数据窗口范围的起始数值
							endValue: 30, // 数据窗口范围的结束数值（一页显示多少条数据）
							type: 'slider',
							maxValueSpan: 30, // 显示数据的条数(默认显示10个)
							handleSize: 0, // 滑动条的 左右2个滑动条的大小
							height: '10', // 组件高度
							width: '92%',
							left: '4%', // 左边的距离
							bottom: 10, // 上边边的距离
							borderColor: 'rgba(0,78,168,0.03)',
							fillerColor: 'rgb(0, 78, 168)', // 滑动块的颜色
							backgroundColor: 'rgba(0,78,168,0.03)', // 两边未选中的滑动条区域的颜色
							showDataShadow: false, // 是否显示数据阴影 默认auto
							showDetail: false, // 即拖拽时候是否显示详细数值信息 默认true
							realtime: true, // 是否实时更新
							filterMode: 'filter',
							brushSelect: false, // 刷选功能，设为false可以防止拖动条长度改变 ************（这是一个坑）
						},
						{
							//没有下面这块的话，只能拖动滚动条，鼠标滚轮在区域内不能控制外部滚动条
							type: 'inside',
							zoomOnMouseWheel: false, //滚轮是否触发缩放
							moveOnMouseMove: true, //鼠标移动能否触发平移
							moveOnMouseWheel: true, //鼠标滚轮能否触发平移
						},
					],
				}
				this.chartRef.setOption(option)
				// 窗口变化时自适应
				window.addEventListener('resize', () => this.chartRef.resize())
			})
		},

		beforeDestroy() {
      if (this.chartRef) {
        this.chartRef.dispose();
      }
    }
	},
}
</script>

<style lang="scss" scoped>
.index {
	width: 100%;
	height: 100%;
	.query {
		height: 88px;
		background: #ffffff;
		border-radius: 10px 10px 10px 10px;
		align-items: center;
		padding: 0 20px;
		position: relative;
		.demo-form-inline {
			width: 100%;
		}
		.btn-box {
			position: absolute;
			right: 14px;
		}
	}
	.valueBox {
		background: #ffffff;
		border-radius: 10px 10px 10px 10px;
		display: flex;
		align-items: center;
		flex-wrap: wrap;
		margin-top: 20px;
		padding: 10px;
		box-sizing: border-box;
		.contain {
			// display: flex;
			background: rgba(0, 78, 168, 0.03);
			border-radius: 8px 8px 8px 8px;
			border-radius: 10px 10px 10px 10px;
			align-items: center;
			padding: 10px 20px;
			margin: 10px;
			box-sizing: border-box;
			// height: 140px;
			justify-content: space-around;
			.box {
				// padding: 10px 20px;

				.label {
					width: auto;
					font-family: 'Barlow-Medium', Arial, Helvetica, sans-serif;
					font-weight: 500;
					font-size: 24px;
					color: rgba(0, 0, 0, 0.5);
					margin-bottom: 10px;
				}
				.val {
					font-size: 36px;
					color: #333333;
					font-weight: bold;
					.unit {
						color: rgba(0, 0, 0, 0.5);
						margin-left: 3px;
						font-size: 36px;
					}
				}
			}
		}
	}
	.head_echart {
		margin: 20px 0;
		width: 100%;
		height: 350px;
		background-color: #fff;
		.chart_content {
			height: 300px;
			width: 100%;
		}
		.nodata{
			font-size: 14px;
			color: #999999;
			text-align: center;
			padding-top: 160px;
		}

		.right{
			float: right;
			display: flex;
			margin-top:15px;
			margin-right: 20px;
			.item{
				padding-left: 40px;
				text-align: right;
				justify-content: right;
				align-items: end;
				position: relative;
				&::before{
					content: '';
						display: block;
						width: 20px;
						height: 20px;
						position: absolute;
						top: 50%;
						left: 10px;
						transform: translateY(-50%);
				}
				&:first-child{
					&::before{
						background: url('~@/assets/imgs/firstBg.png') no-repeat;
						background-size: 100% 100%
					}
				}
				&:nth-child(2){
					&::before{
						background: #FEDB00;
					} 
				}
				&:nth-child(3){
					&::before{
						background: #8DC63F;
					} 
				}
				&:nth-child(4){
					&::before{
						border-top: 2px dashed #ED9A97;
						margin-top:10px;
					} 
				}
			}
		}
	}
}
/deep/ .el-form-item{
	margin-bottom: 0 !important
}
</style>
