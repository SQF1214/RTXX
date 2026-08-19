<template>
  <div class="progress-container" :style="{ height: height }">
    <div v-if="processedData.length > 0" class="progress-list">
      <div class="progress-box flex" v-for="(item, index) in processedData" :key="index">
        <div class="iconWrap flex-center">
          {{ index + 1 }}
        </div>
        <div class="content">
          <div class="info">
            <div class="main-info">
              <span class="value">{{ item.name }} </span>
              <span class="value"> &nbsp;&nbsp;&nbsp;&nbsp;<span style="font-weight: bold;">{{ item.value
                  }}</span></span>
            </div>
          </div>
          <div class="progressContent">
            <el-progress :percentage="item.percentage" :show-text="false" color="#004EA8"
              :stroke-width="8"></el-progress>
          </div>
        </div>
      </div>
    </div>
    <div v-else class="nodata">
      <h3>无数据</h3>
    </div>
  </div>
</template>

<script>
export default {
  name: 'BarChart',
  props: {
    chartData: {
      type: Array,
      required: true,
      default: () => []
    },
    options: {
      type: Object,
      default: () => ({})
    },
    width: {
      type: String,
      default: '100%'
    },
    height: {
      type: String,
      default: '300px'
    },
    autoResize: {
      type: Boolean,
      default: true
    }
  },
  computed: {
    // 将接口数据映射为组件需要的格式
    mappedData() {
      return this.chartData.map(item => ({
        name: item.modeName, // 映射设备部件名称
        value: item.alarmTotal             // 映射总计数值
      }));
    },

    totalCount() {
      return this.mappedData[0]?.value;
    },

    processedData() {
      // 按值排序并计算百分比
      return this.mappedData
        .map(item => ({
          ...item,
          percentage: this.totalCount > 0 ? (item.value / this.totalCount) * 100 : 0
        }))
        .sort((a, b) => b.value - a.value);
    }
  }
};
</script>

<style lang="scss" scoped>
/* 样式保持不变 */
.progress-container {
  padding: 10px;
  overflow-y: auto;
}

.progress-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.progress-box {
  height: 50px;
  background: rgba(0, 78, 168, 0.03);
  border-radius: 8px;
  padding: 10px 0;

  .iconWrap {
    flex-basis: 30px;
    height: 15px;
    background: #004ea8;
    border-radius: 0px 4px 4px 0px;
    margin-right: 20px;
    color: white;
  }

  .content {
    flex: 1;
    display: flex;
    flex-direction: column;
    justify-content: flex-start;

    .info {
      display: flex;
      margin-bottom: 5px;
      flex-wrap: wrap;

      .main-info {
        margin-right: 15px;

        .value {
          font-size: 12px;
          font-weight: 500;
          color: #333;
        }
      }
    }

    .progressContent {
      width: 95%;

      ::v-deep .el-progress-bar {
        padding-right: 0;
      }
    }
  }
}

.nodata {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100%;

  h3 {
    font-size: 14px;
    color: #999;
  }
}

.flex {
  display: flex;
}

.flex-center {
  display: flex;
  justify-content: center;
  align-items: center;
}
</style>