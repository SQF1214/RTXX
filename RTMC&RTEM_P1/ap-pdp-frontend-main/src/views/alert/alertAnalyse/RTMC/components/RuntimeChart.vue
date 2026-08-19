<template>
  <div>
    <div ref="chartRef" :style="{ width: '100%', height: '140px' }"></div>

    <el-dialog 
      title="小停机明细" 
      :visible.sync="dialogVisible" 
      width="600px" 
      :modal-append-to-body="true" 
      :append-to-body='true'>
      <el-button @click="exportShutDownData" style="margin-bottom: 10px;" type="primary">导出</el-button>
      <el-table
        :data="tableData"
        style="width: 100%">
        <el-table-column
          prop="startTime"
          label="开始时间">
        </el-table-column>
        <el-table-column
          prop="endTime"
          label="结束时间">
        </el-table-column>
        <el-table-column
          prop="seconds"
          label="停机时间(秒)"
          width="150">
        </el-table-column>
      </el-table>
      <div slot="footer" class="dialog-footer">
        <el-button @click="dialogVisible=false">取 消</el-button>
      </div>
    </el-dialog>
  </div>
 
</template>

<script>
import { exportExecl } from '@/utils/export.js'
import moment from 'moment'
import * as echarts from 'echarts';
import { pageSmallDown } from '@/api/analyse'
export default {
  name: 'RuntimeChart',
  props: {
    chartData: {
      type: Array,
      required: true
    },
    chartType: {
      type: String,
      required: true,
      validator: value => ['runtime', 'downtime'].includes(value)
    },
    cycleType: {
      type: String,
      default: 'day',
      validator: value => ['day', 'week', 'month'].includes(value)
    },
    autoResize: {
      type: Boolean,
      default: true
    }
  },
  data() {
    return {
      chartInstance: null,
      dialogVisible: false,
      tableData: [],
      type: 'day',
      startDate: null,
      endDate: null,
      current: 1,
      pageSize: 20,
      total: 0
    };
  },
  computed: {
    chartOption() {
      const isRuntime = this.chartType === 'runtime';
      const isDay = this.cycleType === 'day';
      const isWeek = this.cycleType === 'week';
      const isMonth = this.cycleType === 'month';

      const xData = this.chartData.map(item => item.label);
      const yData = this.chartData.map(item => item.value);

      return {
        title: {
          text: isRuntime ? '运行时间趋势' : '小停机次数趋势',
          left: 'left',
          textStyle: {
            color: '#333',
            fontSize: 12,
            fontWeight: 'bold'
          }
        },
        tooltip: {
          trigger: 'axis',
          backgroundColor: 'rgba(0, 0, 0, 0.7)',
          borderWidth: 0,
          textStyle: {
            color: '#fff'
          },
          formatter: (params) => {
            const dataValue = params[0].value;
            const dataName = params[0].name;
            return `${dataName}<br/>${isRuntime ? '运行率' : '停机次数'}: ${dataValue}${isRuntime ? '%' : '次'}`;
          }
        },
        grid: {
          left: '0%',
          right: '0%',
          bottom: '0%',
          top: '20%',
          containLabel: true
        },
        xAxis: {
          type: 'category',
          data: xData,
          axisLine: {
            lineStyle: {
              color: '#ddd'
            }
          },
          interval: this.getInterval(yData),
          axisLabel: {
            color: '#666',
            fontSize: 12,
            // 添加格式化函数处理日期显示
            formatter: (value) => {
              // 当日周期时，只显示"日"部分
              if (this.cycleType === 'day') {
                // 假设value格式是 "MM-DD"，提取DD部分
                
                return value;
              } else if (this.cycleType === 'week') {
                // 周周期显示周数，如"2025-38"显示为"38周"
                const parts = value.split('-');
                if (parts.length > 1) {
                  return `${parts[1]}周`;
                }
                return value + '周';
              } else if (this.cycleType === 'month') {
                // 月周期显示月份，如"2025-09"显示为"9月"
                const parts = value.split('-');
                if (parts.length > 1) {
                  return `${parseInt(parts[1])}月`;
                }
                return value + '月';
              }
              return value;
            }
          }
        },
        yAxis: {
          type: 'value',
          min: isRuntime ? 0 : undefined,
          max: isRuntime ? 100 : undefined,
          axisLine: {
            show: false
          },
          axisTick: {
            show: false
          },
          splitLine: {
            lineStyle: {
              type: 'dashed',
              color: '#eee'
            }
          },
          axisLabel: {
            formatter: isRuntime ? '{value}%' : '{value}',
            color: '#666'
          },
          name: '',
        },
        series: [
          {
            name: isRuntime ? '运行率' : '停机次数',
            type: 'bar',
            data: yData,
            barWidth: '40%',
            itemStyle: {
              color: isRuntime ? '#004EA8' : '#ADCAEE',
              borderRadius: [3, 3, 0, 0]
            }
          }
        ]
      };
    }
  },
  watch: {
    chartOption: {
      handler(newOption) {
        this.updateChart(newOption);
      },
      deep: true
    },
    chartData: {
      handler() {
        this.$nextTick(() => {
          this.updateChart(this.chartOption);
        });
      },
      deep: true
    }
  },
  mounted() {
    this.initChart();
    if (this.autoResize) {
      window.addEventListener('resize', this.resizeChart);
    }
  },
  beforeDestroy() {
    if (this.chartInstance) {
      this.chartInstance.dispose();
      this.chartInstance = null;
    }
    if (this.autoResize) {
      window.removeEventListener('resize', this.resizeChart);
    }
  },
  methods: {

    getInterval(data){
      return data / 10
    },

    initChart() {
      const self = this;
      if (!this.$refs.chartRef) return;

      if (this.chartInstance) {
        this.chartInstance.dispose();
      }

      this.chartInstance = echarts.init(this.$refs.chartRef);
      this.chartInstance.setOption(this.chartOption);
      this.chartInstance.on('click', function (params) {
        if (params.componentType === 'series') {
          if(params.seriesName === '停机次数' || params.seriesName === 'Number of Shutdowns'){
            if(self.cycleType === 'day'){
              self.type = 'day'
              self.startDate = params.name
              self.endDate = params.name
              self.getShutDwonData()
            }else if(self.cycleType === 'week'){
              self.type = 'week'
              const week = params.name.split('-')[1]
              self.startDate = self.getStartDateAndEndDateByWeek(week).startDate
              self.endDate = self.getStartDateAndEndDateByWeek(week).endDate
              self.getShutDwonData()
            }else{
              self.type = 'month'
              self.startDate = self.getStartDateAndEndDateByMonth(params.name).startDate
              self.endDate = self.getStartDateAndEndDateByMonth(params.name).endDate
              self.getShutDwonData()
            }
          }
        }
      });
    },

    handleSizeChange(val) {
      this.pageSize = val
      this.getShutDwonData()
    },
    handleCurrentChange(val) {
      this.current = val
      this.getShutDwonData()
    },

    getStartDateAndEndDateByWeek(week) {
      // 获取当前日期
      const currentDate = moment();

      // 获取当前年份
      const currentYear = currentDate.year();

      // 计算起止日期
      const startDate = moment().set('year', currentYear).set('week', week).startOf('week');
      const endDate = moment().set('year', currentYear).set('week', week).endOf('week');

      return {
        startDate: startDate.format('YYYY-MM-DD'),
        endDate: endDate.format('YYYY-MM-DD')
      };
    },

    getStartDateAndEndDateByMonth(month) {
      // 获取当前日期
      const currentDate = moment();

      // 获取当前年份
      const currentYear = currentDate.year();

      // 计算起止日期
      const startDate = moment().set('year', currentYear).set('month', month-1).startOf('month');
      const endDate = moment().set('year', currentYear).set('month', month-1).endOf('month');

      return {
        startDate: startDate.format('YYYY-MM-DD'),
        endDate: endDate.format('YYYY-MM-DD')
      };
    },

    getShutDwonData(){
      const startDate = this.formatDate(this.startDate)
      const endDate = this.formatDate(this.endDate)
      pageSmallDown({
        current: 1,
        size: -1,
        startTime: startDate,
        endTime: endDate
      }).then(res=>{
        this.tableData = res.data.records
        this.dialogVisible = true
      })
    },

    exportShutDownData(){
      const startDate = this.formatDate(this.startDate)
      const endDate = this.formatDate(this.endDate)
      exportExecl(
        {},
        `/alarm/alarm/dataAnalysis/exportDownData`,
        `小停机明细${startDate}-${endDate}.xlsx`,
        'get',
        {
          startTime: startDate,
          endTime: endDate
        }
      )
    },

    formatDate(dateString){
      if(this.type == 'day'){
        const year = new Date().getFullYear()
        const month = "0" + (parseInt(dateString.split("-")[0])) // 将月份转换为数字，并补全为两位数
        const day = dateString.split("-")[1] // 获取日期部分
        const convertedDate = `${year}-${month.slice(-2)}-${day}`;
        return convertedDate;
      }
      return dateString
    },

    updateChart(newOption) {
      if (this.chartInstance && newOption) {
        this.chartInstance.setOption(newOption, true);
      }
    },
    resizeChart() {
      if (this.chartInstance) {
        this.chartInstance.resize();
      }
    }
  }
};
</script>