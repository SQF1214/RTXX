<template>
  <div class="xiot-container">
    <el-card>
      <el-tabs v-model="activeName" type="card" @tab-click="handleClick">
        <el-tab-pane name="standData">
          <span slot="label">
            <span>系统日志</span>
          </span>
          <StandData v-if="activeName == 'standData'" />
        </el-tab-pane>
      </el-tabs>
    </el-card>
  </div>
</template>

<script>
import StandData from './components/StandData.vue'
export default {
  components: {
    StandData
  },
  data() {
    return {
      activeName: 'standData'
    }
  }
}
</script>
