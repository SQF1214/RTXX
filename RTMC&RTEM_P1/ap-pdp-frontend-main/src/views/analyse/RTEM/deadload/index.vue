<template>
	<div class="index">
		 <div class="search">
      <el-button icon="el-icon-back" @click="back">返回</el-button>
      <h3>大电机电力消耗分析</h3>
    </div>
		<!-- 查询 -->
		<div class="query form-flex form-wrap gap-4 items-center">
			<el-form :inline="true" :model="query" class="demo-form-inline">
				<el-form-item label="日期">
					<el-date-picker :clearable="false" v-model="query.timeRange" type="datetimerange" format="yyyy-MM-dd HH:mm:ss" value-format="yyyy-MM-dd HH:mm:ss" range-separator="至" start-placeholder="开始时间" end-placeholder="结束时间" @change="changeTime" :picker-options="pickerOptions" />
				</el-form-item>
				<el-form-item label="选择SKU">
					<el-select style="width:250px;" clearable v-model="query.sku" placeholder="请选择SKU名称" @change="getData" filterable>
						<el-option v-for="item in query.skuOptions" :key="item" :label="item" :value="item">
						</el-option>
					</el-select>
				</el-form-item>
				<el-form-item class="btn-box">
					<el-button class="query-btn" :disabled="!query.timeRange || query.timeRange.length ==0" type="primary" icon="el-icon-refresh" @click="search()">刷新</el-button>
				</el-form-item>
			</el-form>
		</div>
		<div class="valueBox">
			<div class="contain" style="flex: 1 auto;">
				<div class="box">
					<div class="label">总锅数</div>
					<div class="val" style="color:#004EA8">{{ tableData.totalBatches }}</div>
				</div>
			</div>
			<div class="contain">
				<div class="box">
					<div class="label">平均切换时间</div>
					<div class="val">{{ tableData.avgSwitchTime && tableData.avgSwitchTime.toFixed(1) }}<span class="unit">s</span></div>
				</div>
			</div>
			<div class="contain">
				<div class="box">
					<div class="label">切换时间最小值</div>
					<div class="val">{{ tableData.minSwitchTime.toFixed(1) }}<span class="unit">s</span></div>
				</div>
			</div>
			<div class="contain">
				<div class="box">
					<div class="label">切换时间最大值</div>
					<div class="val">{{ tableData.maxSwitchTime.toFixed(1) }}<span class="unit">s</span></div>
				</div>
			</div>
			<div class="contain">
				<div class="box">
					<div class="label">平均投料时间</div>
					<div class="val">{{ tableData.avgChargeTime.toFixed(1) }}<span class="unit">s</span></div>
				</div>
			</div>
			<div class="contain" style="flex: 1 auto;">
				<div class="box">
					<div class="label">平均排料时间</div>
					<div class="val">{{ tableData.avgDischargeTime.toFixed(1) }}<span class="unit">s</span></div>
				</div>
			</div>
			<div class="contain">
				<div class="box">
					<div class="label">主电机低负载平均时间</div>
					<div class="val">{{ (tableData.avgIdleTime / 1000).toFixed(1) }}<span class="unit">s</span></div>
				</div>
			</div>
			<div class="contain">
				<div class="box">
					<div class="label">主电机低负载平均功率</div>
					<div class="val">{{ ((tableData.maxIdlePower + tableData.minIdlePower)/4).toFixed(1) }}<span class="unit">kw</span></div>
				</div>
			</div>
			<div class="contain" style="flex: 1 auto;">
				<div class="box">
					<div class="label">切换时间2σ值</div>
					<div class="val">{{ tableData.meanPlus2StdDev.toFixed(1)}}<span class="unit">s</span></div>
				</div>
			</div>
		</div>
		<div class="head_echart" v-loading="dataLoading">
			<div ref="chart" class="chart_content" v-if="barData.length>0" />
			<h3 class="nodata" v-else>无数据</h3>
			<div class="right" v-if="barData.length>0">
				<div class="item">换SKU第一锅</div>
				<div class="item">切换时间最长</div>
				<div class="item">切换时间最短</div>
				<div class="item">平均切换时间+2σ值</div>
			</div>
		</div>
	</div>
</template>

<script>
import { getSkuList, getDeadload } from '@/api/analyse/index.js'
import { mapGetters } from 'vuex'
export default {
	name: 'index',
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
          const maxValidTime = minTime + 6 * 24 * 60 * 60 * 1000; // 开始日期+6天（共7天）
					const minValidTime = minTime - 6 * 24 * 60 * 60 * 1000; // 开始日期+6天（共7天）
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
				avgSwitchTime: 0,
				minSwitchTime: 0,
				maxSwitchTime: 0,
				avgChargeTime: 0,
				avgDischargeTime: 0,
				avgIdleTime: 0,
				maxIdlePower: 0,
				minIdlePower: 0,
				meanPlus2StdDev: 0,
			},
			barData: [],
			allBarData: [],
			lineData: [],
			allLineData: [],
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
			getDeadload({
				startTime: startTime,
				endTime: endTime,
				compoundName: this.query.sku
			}).then(res=>{
				this.allBarData = res.data.barChartData
				this.allLineData = res.data.lineChartData
				this.barData = res.data.barChartData
				this.lineData = res.data.lineChartData
				setTimeout(() => {
					this.dataLoading = false
					this.initChart()
					let minIdlePower = 0
					if(typeof(res.data.tableData.minIdlePower)==='number'){
						if(res.data.tableData.minIdlePower<0){
							minIdlePower = Math.abs(res.data.tableData.minIdlePower) / 2
						}else{
							minIdlePower = res.data.tableData.minIdlePower
						}
					}
					this.tableData = {
						totalBatches: typeof(res.data.tableData.totalBatches)==='number'?res.data.tableData.totalBatches:0,
						avgSwitchTime: typeof(res.data.tableData.avgSwitchTime)==='number'?res.data.tableData.avgSwitchTime:0,
						minSwitchTime: typeof(res.data.tableData.minSwitchTime)==='number'?res.data.tableData.minSwitchTime:0,
						maxSwitchTime: typeof(res.data.tableData.maxSwitchTime)==='number'?res.data.tableData.maxSwitchTime:0,
						avgChargeTime: typeof(res.data.tableData.avgChargeTime)==='number'?res.data.tableData.avgChargeTime:0,
						avgDischargeTime: typeof(res.data.tableData.avgDischargeTime)==='number'?res.data.tableData.avgDischargeTime:0,
						avgIdleTime: typeof(res.data.tableData.avgIdleTime)==='number'?res.data.tableData.avgIdleTime:0,
						maxIdlePower: typeof(res.data.tableData.maxIdlePower)==='number'?res.data.tableData.maxIdlePower:0,
						minIdlePower: minIdlePower,
						meanPlus2StdDev: typeof(res.data.tableData.meanPlus2StdDev)==='number'?res.data.tableData.meanPlus2StdDev:0,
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
		// changeType(type){
		// 	this.query.sku = null
		// 	if(type==2){
		// 		this.getSku()
		// 	}else{
		// 		this.getData()
		// 	}
		// },
		search() {
			if(!this.query.timeRange || this.query.timeRange.length ==0 || !this.query.timeRange[0] || !this.query.timeRange[0]){
				this.$message.warning('起止时间必选！')
				return
			}
			this.getData()
		},

		initBarData(){
			const data = []
			let prevData = null
			this.barData.forEach((item, index)=>{
				// todo 判断是否有上一锅，如果正好切换SKU，记录第一锅标记
				let isFirst = false
				if(prevData && prevData.compoundName !== item.compoundName){
					isFirst = true
				}
				data.push({
					index: index,
					value: (item.maxChargeTime + item.maxDischargeTime).toFixed(1),
					maxChargeTime: item.maxChargeTime.toFixed(1),
					maxDischargeTime: item.maxDischargeTime.toFixed(1),
					compoundName: item.compoundName,
					sort: item.batchNum,
					isFirst: isFirst,
					runNum: item.runNum,
					time: item.time
				})
				prevData = item
			})
			return data
		},

		initLineData(){
			const data = []
			this.lineData.forEach(item=>{
				data.push({
					value: ((item.chargeIdlePowerDuration + item.dischargeIdlePowerDuration) / 1000).toFixed(1),
					avgPower: ((item.chargeIdlePowerAvg + item.dischargeIdlePowerAvg) / 2).toFixed(1),
					compoundName: item.compoundName,
					sort: item.batchNum
				})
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

		getAvgTimeIndex(type){
			let index
			if(type==='max'){
				index = this.barData.findIndex(item=>{
					return this.tableData.maxSwitchTime.toFixed(1)  == (item.maxChargeTime + item.maxDischargeTime).toFixed(1)
				})
			}else{
				index = this.barData.findIndex(item=>{
					return this.tableData.minSwitchTime.toFixed(1)  == (item.maxChargeTime + item.maxDischargeTime).toFixed(1)
				})
			}
			return index
		},

		initChart() {
			const textureImg = new Image();
			textureImg.src = this.bgBar;
			this.$nextTick(() => {
				if(this.chartRef){
					this.chartRef.dispose()
				}
				const chartDom = this.$refs.chart
				this.chartRef = this.$echarts.init(chartDom)
				const barChartData = this.initBarData()
				const lineChartData = this.initLineData()

				const maxIdlePowerAvgIndex = this.getAvgTimeIndex('max')
				const minIdlePowerAvgIndex = this.getAvgTimeIndex('min')
				const xAxisData = this.initX()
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
							interval: 0,
							// rotate: 30,
						},
						axisTick: {
							show: false, // 隐藏刻度线
						},
						axisLine: { show: false }, // 隐藏 X 轴线
					},
					yAxis: {
						type: 'value',
						name: '换锅持续时间(s)',
						nameTextStyle: {
							padding:[0,0,0,this.lan==='en'?60:10]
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
									if(maxIdlePowerAvgIndex === params.data.index){
										return '#FEDB00'
									}else if(minIdlePowerAvgIndex === params.data.index){
										return '#8DC63F'
									} else if (params.data.isFirst) {
										return {
											image: this.createStripePattern('#004EA8'), // 使用 canvas 斜线纹理
											repeat: 'repeat'
										}
									}else{
										return '#004EA8'
									}
								}
							},
							markLine: {
								silent: true, // 禁用交互事件
								symbol: 'none', // 隐藏箭头
								label: { show: false }, // 隐藏标签
								data: [
									// 自定义水平线（Y轴位置）
									{
										yAxis: this.tableData.meanPlus2StdDev + this.tableData.avgSwitchTime,
										lineStyle: {
											color: '#ED9A97', // 自定义标注线颜色
											type: 'dashed', // 线型（solid/dashed/dotted）
											width: 2,
										},
									},
								],
							},
							barWidth: '25',
						},
						{
							name: '投料排料空载时间',
							type: 'line',
							data: lineChartData,
							// smooth: true,
							color: '#FEDB00',
						},
					],
					tooltip: {
						trigger: 'item', // 改为item触发
						formatter: function (params) {
							// 根据系列类型显示不同内容
							const color = params.color
							if (params.seriesType === 'line') {
								return `
									<div>
										${params.marker} 
										${params.data.compoundName}-${params.data.sort}:
									</div>
									<div>
											<div>电机低负载时间: ${params.data.value}s</div>
											<div>低负载平均功率: ${params.data.avgPower}kw</div>
										</div>
								`
							} else if (params.seriesType === 'bar') {
								return `
										<div>
											${params.marker} 
											${params.data.compoundName}
										</div>
										<div>
											<div>批次号: ${params.data.runNum}-${params.data.sort}</div>
											<div>总时间: ${params.data.value}s</div>
											<div>投料时间: ${params.data.maxChargeTime}s</div>
											<div>排料时间: ${params.data.maxDischargeTime}s</div>
											<div>时间: ${params.data.time}</div>
										</div>
									`
							}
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
							height: '0', // 组件高度
							width: '0',
							left: '96%', // 左边的距离
							right: 4, // 右边的距离
							top: 5,
							bottom: 10, // 上边边的距离
							borderColor: 'transparent',
							fillerColor: '#dedfe0', // 滑动块的颜色
							backgroundColor: 'transparent', // 两边未选中的滑动条区域的颜色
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
	},
}
</script>

<style lang="scss" scoped>
.index {
	width: 100%;
	height: 100%;
	.search{
    display: flex;
    align-items: between;
    justify-content: left;
    margin-bottom: 10px;
    h3{
      margin: 5px 10px;
      color: #666666;
    }
  }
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
