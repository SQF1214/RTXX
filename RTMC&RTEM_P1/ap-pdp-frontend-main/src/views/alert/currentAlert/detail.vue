<template>
	<!-- 当前报警详情 -->
	<div class="detail">
		<el-button class="return-btn" type="primary" @click="back()">返回</el-button>
		<el-tabs v-model="tabName" @tab-click="handleTab">
			<el-tab-pane v-for="(item,index) in tabs" :key="index" :label="item.label" :name="item.tabName">
				<component v-if="item.tabName === tabName" :is="item.pageName" :detailData="detailData">
				</component>
			</el-tab-pane>
		</el-tabs>
	</div>
</template>

<script>
import AlarmHandle from '../components/AlertHandle'
import Guidebook from '../components/Guidebook'
import Suggestion from '../components/Suggestion'
export default {
	name: 'detail',

	components: {
		AlarmHandle,
		Guidebook,
		Suggestion,
	},

	data() {
		return {
			tabName: 'alarmHandle',
			tabs: [
				{
					label: '报警处置',
					tabName: 'alarmHandle',
					pageName: 'AlarmHandle',
				},
				{
					label: '处置建议',
					tabName: 'suggestion',
					pageName: 'Suggestion',
				},
				{
					label: '指导手册',
					tabName: 'guidebook',
					pageName: 'Guidebook',
				},
			],
			detailData: {
				type: 'edit',
			},
		}
	},

	methods: {
		handleTab(tab, event) {
			this.tabName = tab.name
		},

		back(){
			this.$router.push({ path: '/alert/currentAlert' })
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
