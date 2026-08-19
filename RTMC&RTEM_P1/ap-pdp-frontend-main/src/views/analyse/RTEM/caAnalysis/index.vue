<template>
	<div class="index">
		 <div class="search">
      <el-button icon="el-icon-back" @click="back">返回</el-button>
      <h3>压缩空气消耗分析</h3>
    </div>
		<!-- 查询 -->
		<div class="query form-flex form-wrap gap-4 items-center">
			<el-form :inline="true" :model="query" class="demo-form-inline">
				<el-form-item label="日期">
					<el-date-picker :clearable="false" v-model="query.timeRange" type="datetimerange" format="yyyy-MM-dd HH:mm:ss" value-format="yyyy-MM-dd HH:mm:ss" range-separator="至" start-placeholder="开始时间" end-placeholder="结束时间" @change="changeTime" />
				</el-form-item>
        <el-form-item label="选择周期">
					<el-select v-model="query.type" placeholder="请选择周期" @change="getChartData">
						<el-option v-for="item in cycleList" :key="item.id" :label="item.label" :value="item.id">
						</el-option>
					</el-select>
				</el-form-item>
				<el-form-item>
					<el-button class="query-btn" type="primary" @click="handleSearch('7')">最近7天</el-button>
					<el-button type="primary" @click="handleSearch('15')">最近15天</el-button>
					<el-button type="primary" @click="handleSearch('30')">最近30天</el-button>
				</el-form-item>
				<el-form-item class="btn-box">
					<el-button class="query-btn" :disabled="(!query.timeRange || query.timeRange.length ==0) || query.type=='15min'" type="primary" icon="el-icon-export" @click="exportData()">导出锅平均统计</el-button>
					<el-button class="query-btn" type="primary" :disabled="!query.timeRange || query.timeRange.length ==0" icon="el-icon-refresh" @click="search()">刷新</el-button>
				</el-form-item>
			</el-form>
		</div>
		<div class="head_echart" v-loading="loading.dataLoading4">
			<div ref="chart4" class="chart_content" v-if="data.chartData4.length>0" />
			<h3 class="nodata" v-else>无数据</h3>
      	<div class="right" v-if="data.chartData4.length>0">
			</div>
		</div>
		<div class="head_echart" v-loading="loading.dataLoading">
			<div ref="chart" class="chart_content" v-if="data.chartData.length>0" />
			<h3 class="nodata" v-else>无数据</h3>
      	<div class="right" v-if="data.chartData.length>0">
			</div>
		</div>
    <div class="head_echart" v-loading="loading.dataLoading1">
			<div ref="chart1" class="chart_content" v-if="data.chartData1.length>0" />
			<h3 class="nodata" v-else>无数据</h3>
      	<div class="right" v-if="data.chartData1.length>0">
			</div>
		</div>
		<div class="head_echart" v-loading="loading.dataLoading2">
			<div ref="chart2" class="chart_content" v-if="data.chartData2.length>0" />
			<h3 class="nodata" v-else>无数据</h3>
      	<div class="right" v-if="data.chartData2.length>0">
			</div>
		</div>
		<div class="head_echart" v-loading="loading.dataLoading3">
			<div ref="chart3" class="chart_content" v-if="data.chartData3.length>0" />
			<h3 class="nodata" v-else>无数据</h3>
      	<div class="right" v-if="data.chartData3.length>0">
			</div>
		</div>
	</div>
</template>

<script>
import { getEnergyAnalysis, getCaPerBacth } from '@/api/analyse/index.js'
import { mapGetters } from 'vuex'
import chartOption from './chart'
import { exportExecl } from '@/utils/export.js'
import moment from 'moment'
export default {
	name: 'Cycle',
	components: {},
	data() {
		return {
      cycleList: [{
        id: '15min',
        label: '每15分钟',
      },{
        id: 'hour',
        label: '每小时',
      },{
        id: 'day',
        label: '每日',
      },{
        id: 'week',
        label: '每周',
      },{
        id: 'month',
        label: '每月',
      }],
			query: {
				timeRange: [new Date(new Date(new Date().getTime() - 3 * 60 * 60 * 1000).setHours(0, 0, 0, 0)), new Date(new Date().setHours(23, 59, 59, 999))],
				type: '15min'
			},
			data: {
        chartData: [],
        chartData1: [],
        chartData2: [], 
        chartData3: [],
				chartData4: []
      },
      loading: {
        dataLoading: false,
        dataLoading1: false,
        dataLoading2: false,
        dataLoading3: false,
        dataLoading4: false
      },

      chartRef: {
        chartRef: null,
        chartRef1: null,
        chartRef2: null,
        chartRef3: null,
				chartRef4: null
      },

			titLeft: {
				chart: [200, 60],
				chart1: [130, 55],
				chart2: [310, 115],
				chart3: [220, 95],
				chart4: [55, -30],
				chart5: [-150, -20],
			}
		}
	},

  computed: {
    ...mapGetters([
      'lan'
    ])
  },

	mounted() {
		this.getChartData()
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
					type: this.query.type
				},
        `/device/export/batch-num-energy-analysis/ca`,
        `锅平均压缩空气消耗`,
        'post'
      )
		},

		handleSearch(type){
			this.query.type = 'day'
			let timeRange = ['', '']
			timeRange[1] = new Date(new Date().setHours(23, 59, 59, 999))
			if(type == '7'){
				timeRange[0] = new Date(new Date(new Date().getTime() - 7 * 24 * 60 * 60 * 1000).setHours(0, 0, 0, 0))
			}else if(type == '15'){
				timeRange[0] = new Date(new Date(new Date().getTime() - 15 * 24 * 60 * 60 * 1000).setHours(0, 0, 0, 0))
			}else if(type == '30'){
				timeRange[0] = new Date(new Date(new Date().getTime() - 30 * 24 * 60 * 60 * 1000).setHours(0, 0, 0, 0))
			}
			this.query.timeRange = timeRange
			this.getChartData()
		},

		back(){
      this.$router.push('/analyse/RTEM')
    },

    getChartData(){
			this.getPerBatchData('chart4', '锅平均压缩空气消耗(CF/锅)', 'dataLoading4', 'chartData4', 'chartRef4')
      this.getData('P-M-4-CA-RAM', 'chart', '上顶栓压缩空气消耗统计(CF)', 'dataLoading', 'chartData', 'chartRef')
			this.getData('P-M-4-CA-RAM-Flowrate', 'chart1', '上顶栓压缩空气流速(CFM)', 'dataLoading1', 'chartData1', 'chartRef1', 'none')
			this.getData('P-M-4-CA-Other', 'chart2', '其他设备压缩空气消耗统计(CF)', 'dataLoading2', 'chartData2', 'chartRef2')
			this.getData('P-M-4-CA-Other-Flowrate', 'chart3', '其他设备压缩空气流速(CFM)', 'dataLoading3', 'chartData3', 'chartRef3', 'none')
    },

		getPerBatchData(dom, title, loading, chartData, chartRef){
			this.loading[loading] = true
			let startTime = new Date(this.query.timeRange[0])
			let endTime = new Date(this.query.timeRange[1])
			startTime.setUTCHours(startTime.getUTCHours(), startTime.getUTCMinutes(), startTime.getUTCSeconds(), 0)
			endTime.setUTCHours(endTime.getUTCHours(), endTime.getUTCMinutes(), endTime.getUTCSeconds(), 0)
			getCaPerBacth({
				startTime: startTime,
				endTime: endTime,
				type: this.query.type
			}).then(res=>{
				this.data[chartData] = res.data?.chartData? res.data.chartData : []
				setTimeout(() => {
					this.loading[loading] = false
					if(this.data[chartData].length>0){
						this.initChart2(dom, title, this.data[chartData], chartRef)
					}
				}, 1000)
				
			}).catch(err=>{
				this.dataLoading = false
			})
		},

		getData(metirc, dom, title, loading, chartData, chartRef, type){
			this.loading[loading] = true
			let startTime = new Date(this.query.timeRange[0])
			let endTime = new Date(this.query.timeRange[1])
			startTime.setUTCHours(startTime.getUTCHours(), startTime.getUTCMinutes(), startTime.getUTCSeconds(), 0)
			endTime.setUTCHours(endTime.getUTCHours(), endTime.getUTCMinutes(), endTime.getUTCSeconds(), 0)
			getEnergyAnalysis({
				index: 'device_metrics_electricity',
				startTime: startTime,
				endTime: endTime,
        metric: metirc,
        type: type || this.query.type
			}).then(res=>{
				this.data[chartData] = res.data?.chartData? res.data.chartData : []
				setTimeout(() => {
					this.loading[loading] = false
          if(this.data[chartData].length>0){
            this.initChart(dom, title, this.data[chartData], chartRef, type)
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
			this.getChartData()
		},
		search() {
      if(!this.query.timeRange || this.query.timeRange.length ==0 || !this.query.timeRange[0] || !this.query.timeRange[0]){
				this.$message.warning('起止时间必选！')
				return
			}
			this.getChartData()
		},

    initTime(time, type){
      switch (this.query.type) {
        case '15min':
				case 'hour':
          return moment(new Date(time)).format('MM-DD HH:mm')
        case 'day':
          return moment(new Date(time)).format('MM-DD')
        case 'month':
          return moment(new Date(time)).format('YYYY-MM')
        default:
          return time
      }
    },

		initChartData(chartData){
			const data = []
			chartData.forEach((item, index)=>{
				data.push({
					value: item.value.toFixed(2),
          time: item.time || item.DateTime
				})
			})
			return data
		},

		initX(chartData, type){
			const data = []
			chartData.forEach(item=>{
				if(item.time){
					data.push(this.initTime(item.time, type))
				} else if(item.timestamp){
					data.push(this.initTime(item.timestamp, type))
				}
			})
			return data
		},

		initChart(dom, title, data, chartRef, type) {
      const self = this
			this.$nextTick(() => {
				if(this.chartRef[chartRef]){
					this.chartRef[chartRef].dispose()
				}
				const chartDom = this.$refs[dom]
				this.chartRef[chartRef] = this.$echarts.init(chartDom)
				const chartData = this.initChartData(data)
				const xAxisData = this.initX(data, type)
				const option = chartOption.option1
        option.xAxis.data = xAxisData
        option.yAxis.nameTextStyle = {
          padding:[0,0,0,this.lan==='en'? this.titLeft[dom][0] : this.titLeft[dom][1]],
					color: '#000000',
					fontSize: '14px'
        }
        option.yAxis.name = title
				if(type==='none'){
					option.color = ['rgb(224, 180, 0)']
				}else{
					option.color = ['rgb(31, 96, 196)']
				}
				if(title == '其它设备压缩空气消耗统计(CF)' || title == '其它设备压缩空气流速(CFM)'){
					option.series[0].color = '#ADCAEE'
				}else{
					option.series[0].color = '#004EA8'
				}
        option.series[0].type = type === 'none' ? 'line': 'bar'
        option.series[0].data = chartData
				option.xAxis.axisLabel.interval = this.getInterval(xAxisData.length)
				this.chartRef[chartRef].setOption(option)
        
				// 窗口变化时自适应
				window.addEventListener('resize', () => this.chartRef[chartRef] .resize())
			})
		},

		initData(chartData, idx){
			const data = []
			chartData.forEach((item, index)=>{
				data.push({
					value: item[idx]?item[idx].toFixed(2):null,
					batchCount: item.batchCount,
					time: item.time,
					totalOther: item.totalOther.toFixed(2),
					totalCA: item.totalCA.toFixed(2),
					energyPerBatch: item.energyPerBatch?item.energyPerBatch.toFixed(2):null,
					totalEnergy: item.totalEnergy.toFixed(2)
				})
			})
			return data
		},

		initChart2(dom, title, data, chartRef) {
      const self = this
			this.$nextTick(() => {
				if(this.chartRef[chartRef]){
					this.chartRef[chartRef].dispose()
				}
				const chartDom = this.$refs[dom]
				this.chartRef[chartRef] = this.$echarts.init(chartDom)
				const xAxisData = this.initX(data)
				const data1 = this.initData(data, 'totalCA')
				const data2 = this.initData(data, 'totalOther')
				let data3 = []
				const option = chartOption.option2
        option.xAxis.data = xAxisData

				// 关键：type为15min时隐藏第二y轴和第三legend
				if(this.query.type !== '15min'){
					data3 = this.initData(data, 'energyPerBatch')
					option.legend.data[2] = '锅平均消耗'
					option.yAxis[1] = {
						type: 'value',
						name: '锅平均消耗(CF)',
						axisTick: {
							show: false, // 隐藏刻度线
						},
						axisLabel: {
							formatter: function (value) {
								return Number(value).toFixed(1)
							},
						},
						nameTextStyle : {
							padding:[0,0,0,this.lan==='en'? this.titLeft['chart5'][0] : this.titLeft['chart5'][1]],
							color: '#000000',
							fontSize: '14px'
						},
						axisLine: { show: false }, // 隐藏 Y 轴线
					}
				}else{
					option.legend.data = option.legend.data.slice(0,2) // 只保留前两个legend
					option.yAxis[1] = {}
				}

				option.yAxis[0].nameTextStyle = {
          padding:[0,0,0,this.lan==='en'? this.titLeft[dom][0] : this.titLeft[dom][1]],
					color: '#000000',
					fontSize: '14px'
        }
				
        option.series[0].data = data1
				option.series[1].data = data2
				option.series[2].data = data3
				option.xAxis.axisLabel.interval = this.getInterval(xAxisData.length)
				this.chartRef[chartRef].setOption(option)
        
				// 窗口变化时自适应
				window.addEventListener('resize', () => this.chartRef[chartRef] .resize())
			})
		},

		getInterval(count){
			return count / 15 > 0 ? Math.floor(count / 15) : 0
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
		height: 300px;
		background-color: #fff;
		.chart_content {
			height: 300px;
			width: 100%;
		}
		.nodata{
			font-size: 14px;
			color: #999999;
			text-align: center;
			padding-top: 140px;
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
						background: #FEDB00;
					} 
				}
				&:nth-child(2){
					&::before{
						background: #ADCAEE;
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
