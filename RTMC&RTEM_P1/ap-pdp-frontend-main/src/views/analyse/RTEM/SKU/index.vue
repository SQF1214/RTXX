<template>
	<!-- 当前报警详情 -->
	<div class="detail">
    <div class="search">
      <el-button icon="el-icon-back" @click="back">返回</el-button>
      <h3>SKU能耗分析</h3>
    </div>
		<el-tabs v-model="tabName" @tab-click="handleTab">
			<el-tab-pane v-for="(item,index) in tabs" :key="index" :label="item.label" :name="item.tabName">
				<component v-if="item.tabName === tabName" :is="item.pageName">
				</component>
			</el-tab-pane>
		</el-tabs>
	</div>
</template>

<script>
import Cycle from './components/cycle'
import Total from './components/total'
export default {
	name: 'detail',

	components: {
		Cycle,
		Total
	},

	data() {
		return {
			tabName: 'total',
			tabs: [
				{
					label: 'SKU按锅分析',
					tabName: 'total',
					pageName: 'Total',
				},
				{
					label: 'SKU周期分析',
					tabName: 'cycle',
					pageName: 'Cycle',
				}
			],
		}
	},

	methods: {
		handleTab(tab, event) {
			this.tabName = tab.name
		},
    back(){
      this.$router.push('/analyse/RTEM')
    }
	},
}
</script>

<style lang="scss" scoped>
.detail {
	width: 100%;
	height: calc(100vh - 70px);
	position: relative;
	.return-btn {
		position: absolute;
		right: 20px;
		top: 3px;
		z-index: 2;
	}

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
}
/deep/.el-tabs {
	width: 100%;
	height: 100%;
	background: #f1f8ff;
}
/deep/ .el-tabs__header {
	background-color: #fff !important;
	border-radius: 10px 10px 0 0;
	padding: 0 20px;
	margin-bottom: 0px;
}
</style>
