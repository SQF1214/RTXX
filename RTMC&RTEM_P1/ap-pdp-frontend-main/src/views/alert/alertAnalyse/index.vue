<template>
  <div class="map-container">
    <el-card>
      <el-form ref="form" :model="form" :inline="true">
        <el-form-item label="功能区域">
          <el-select v-model="area" placeholder="请选择">
            <el-option label="RTMC" value="RTMC" />
            <el-option label="RTEM" value="RTEM" />
          </el-select>
        </el-form-item>
        <el-form-item label="时间">
          <el-date-picker
            v-model="form.timeRange"
            type="daterange"
            range-separator="至"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            value-format="yyyy-MM-dd"
            :picker-options="pickerOptions"
            @change="handleTimeChange"
          >
          </el-date-picker>
        </el-form-item>
        <el-form-item>
          <el-button
            class="query-btn"
            type="primary"
            icon="el-icon-search"
            @click="handleSearch()"
            >查询</el-button
          >
          <el-button
            type="primary"
            icon="el-icon-refresh-right"
            @click="handleReset()"
            >重置</el-button
          >
        </el-form-item>
      </el-form>
    </el-card>
    <!-- 动态组件容器 -->
    <div class="component-container">
      <RTEM :timeRange="form.timeRange" v-if="area === 'RTEM'" />
      <RTMC :startTime="form.timeRange[0]" :endTime="form.timeRange[1]" v-else />
    </div>
  </div>
</template>

<script>
import RTEM from './RTEM'
import RTMC from './RTMC'

export default {
  components: {
    RTEM,
    RTMC
  },
  data() {
    // 保存表单的初始状态
    const initialFormState = {
      name2: '',
      timeRange: [],
    }

    return {
      area: 'RTMC',
      form: { ...initialFormState },
      initialFormState, // 保存初始状态引用
      startTime: '',
      endTime: '',
      // 日期选择器配置
      pickerOptions: {
        onPick: ({ maxDate, minDate }) => {
          // 记录用户选择的第一个日期
          this.firstSelectedDate = minDate ? minDate.getTime() : null
        },
        disabledDate: (time) => {
          const { firstSelectedDate } = this
          // 三个月的时间戳（约90天）
          const threeMonths = 90 * 24 * 3600 * 1000

          // 如果没有选择第一个日期，则不限制
          if (!firstSelectedDate) return false

          // 限制选择范围在三个月内
          return (
            time.getTime() < firstSelectedDate - threeMonths ||
            time.getTime() > firstSelectedDate + threeMonths
          )
        },
      },
      firstSelectedDate: null, // 记录用户选择的第一个日期的时间戳
    }
  },
  created() {
    // 设置默认时间为最近1个月
    this.setDefaultTimeRange()
    // 自动执行查询
    this.$nextTick(() => {
      this.handleSearch()
    })
  },
  methods: {
    // 新增方法：设置默认时间范围为最近三个月[2](@ref)
    setDefaultTimeRange() {
      const end = new Date() // 当前日期
      const start = new Date()
      start.setMonth(end.getMonth() - 1) // 1个月前的日期[2](@ref)

      // 格式化日期为 YYYY-MM-DD[2](@ref)
      const formatDate = (date) => {
        const year = date.getFullYear()
        const month = String(date.getMonth() + 1).padStart(2, '0')
        const day = String(date.getDate()).padStart(2, '0')
        return `${year}-${month}-${day}`
      }

      const startFormatted = formatDate(start)
      const endFormatted = formatDate(end)

      // 更新 timeRange 和 startTime/endTime
      this.form.timeRange = [startFormatted, endFormatted]
      this.startTime = startFormatted
      this.endTime = endFormatted
    },
    handleTimeChange(timeRange) {
      if (timeRange && timeRange.length === 2) {
        this.startTime = timeRange[0]
        this.endTime = timeRange[1]
      } else {
        this.startTime = ''
        this.endTime = ''
      }
      // 选择完成后重置firstSelectedDate，以便下一次选择
      this.firstSelectedDate = null
    },
    // 点击查询按钮时调用子组件的方法
    handleSearch() {
      if (this.$refs.deviceViewRef) {
        this.$refs.deviceViewRef.getList()
      }
    },
    // 重置表单
    handleReset() {
      // 使用扩展运算符创建新对象，确保响应式更新
      this.form = { ...this.initialFormState }

      // 重置时间范围
      this.setDefaultTimeRange()
      this.endTime = ''

      // 重置firstSelectedDate
      this.firstSelectedDate = null

      // 重置后重新查询
      this.handleSearch()
    },
  },
}
</script>

<style lang="scss" scoped>
::v-deep .el-card__body {
  padding: 5px 20px;
}

.map-container {
  // height: calc(100vh - 90px);
  display: flex;
  flex-direction: column;
}

.component-container {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
}

.el-form-item--mini.el-form-item,
.el-form-item--small.el-form-item {
  margin-bottom: 0;
}

.right-align-buttons {
  float: right;
}
</style>
