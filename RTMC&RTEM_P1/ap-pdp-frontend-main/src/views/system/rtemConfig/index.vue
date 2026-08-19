<template>
  <div class="index">
    <el-tabs v-model="activeTab" @tab-click="handleTab">
      <el-tab-pane label="PM配置" name="pmConfig"></el-tab-pane>
      <el-tab-pane label="能耗预估值配置" name="consumption"></el-tab-pane>
    </el-tabs>
    <div class="tabs__content">
      <component :is="activeTabComponent"></component>
    </div>
  </div>
</template>

<script>
import pmConfig from './components/pmConfig.vue'
import consumption from './components/consumption.vue'

export default {
  name: 'Index',
  components: {
    pmConfig,
    consumption
  },
  data() {
    return {
      activeTab: 'pmConfig'
    }
  },
  computed: {
    activeTabComponent() {
      return this.activeTab === 'pmConfig' ? 'pmConfig' : 'consumption'
    }
  },
  methods: {
    handleTab(tab) {
      this.activeTab = tab.name
    }
  }
}
</script>