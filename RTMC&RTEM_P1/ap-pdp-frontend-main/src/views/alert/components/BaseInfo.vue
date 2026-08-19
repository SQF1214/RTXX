<template>
	<!-- 基础信息 -->
	<div class="main">
    <div class="main-info">
      <div class="label">报警编号:</div>
      <div class="value">{{basicInfo.alarmLogId}}</div>
    </div>
    <div class="main-info">
      <div class="label">报警级别:</div>
      <div class="value">
        <div class="levelBox1" v-if="basicInfo.level ==1">一般</div>
        <div class="levelBox2" v-else>严重</div>
      </div>
    </div>
    <div class="main-info">
      <div class="label">区域:</div>
      <div class="value">{{basicInfo.area}}</div>
    </div>
    <div class="main-info">
      <div class="label">设备名称:</div>
      <div class="value">{{basicInfo.equipmentName}}</div>
    </div>
    <div class="main-info">
      <div class="label">部件名称:</div>
      <div class="value">{{basicInfo.equipmentPartName}}</div>
    </div>
    <div class="main-info">
      <div class="label">子部件名称:</div>
      <div class="value">{{basicInfo.subPartName}}</div>
    </div>
    <div class="main-info">
      <div class="label">传感器数据触发时间:</div>
      <div class="value">{{basicInfo.createTime}}</div>
    </div>
    <div class="main-info" v-if="basicInfo.recoveryTime">
      <div class="label">传感器数据恢复时间:</div>
      <div class="value">{{basicInfo.recoveryTime}}</div>
    </div>
    <div class="main-info">
      <div class="label">触发数据:</div>
      <div class="value">
        <div v-for="item in basicInfo.alarms">
          {{ item.label?item.label + ':' : ''}} {{ item.value }}
        </div>
      </div>
    </div>
    <div class="main-info">
      <div class="label">阈值要求:</div>
      <div class="value">{{basicInfo.description}}</div>
    </div>
  </div>
</template>

<script>
export default {
	name: 'BaseInfo',
  props: {
    basicInfo: {
      type: Object,
      default: () => ({})
    }
  }
}
</script>
<style lang="scss" scope>

.main {
  height: calc(100% - 35px);
  background: rgba(0, 78, 168, 0.03);
  border-radius: 8px 8px 8px 8px;
  margin-top: 20px;
  padding: 16px 15px 16px 15px;
  display: flex;
  flex-direction: column;
  justify-content: space-around;
  .main-info {
    display: flex;
    flex: 1;
    .label {
      font-weight: 400;
      font-size: 14px;
      width: 150px;
      color: #555555;
      line-height: 30px;
    }
    .value {
      flex: 1;
      font-weight: 500;
      font-size: 14px;
      color: #333333;
      line-height: 30px;
      font-family: "Barlow-Medium", Arial, Helvetica, sans-serif;
    }
  }
}

</style>