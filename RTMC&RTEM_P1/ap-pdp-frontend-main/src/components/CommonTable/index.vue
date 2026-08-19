<template>
	<div class="orderTable">
		<el-table :show-header="true" height="100%" :data="tableData" stripe v-loading="loading" :tree-props="treeProps" @selection-change="handleSelectionChange" @row-click="handleRowClick" :row-style="rowStyle">
			<template v-for="(item) in tableHeaders">
				<!-- 操作按钮 -->
				<el-table-column v-if="item.prop === 'handles'" :key="formName + item.prop" :prop="item.prop" :label="item.label" :fixed="item.fixed" :width="item.width">
					<template #default="scope">
						<div class="table-btn is-link " v-for="(item, index) in handles" :key="index">
							<!-- 普通用户只拥有查看权限 -->
							<el-button size="mini" type="text" :icon="item.icon" @click="handleClickBtn(item.type, scope.row)">{{item.label}}</el-button>
						</div>
					</template>
				</el-table-column>
				<!-- 序号 -->
				<el-table-column v-else-if="item.prop === 'serialNumber'" :key="item.prop" :prop="item.prop" :label="item.label" :fixed="item.fixed" :width="item.width">
					<template #default="scope">
						{{scope.$index+1}}
					</template>
				</el-table-column>
				<!-- 选择框 -->
				<el-table-column v-else-if="item.prop === 'selectArray'" :type="item.type" :key="item.prop" :prop="item.prop" :width="item.width || '55'" :fixed="item.fixed">
				</el-table-column>
				<!-- 图片 -->
				<el-table-column v-else-if="item.prop === 'photo' || item.type === '3000'" :prop="item.prop" :label="item.label" :key="item.prop">
					<template #default="scope">
						<div class="table-img">
							<div class="table__img">
								<el-popover style="text-align:center" placement="left" trigger="click">
									<template #reference>
										<el-image :src="scope.row[item.prop]" fit="contain">
										</el-image>
									</template>
									<el-image style="width: 120px; height: auto;" :src="scope.row[item.prop]" fit="contain">
									</el-image>
								</el-popover>
							</div>
						</div>
					</template>
				</el-table-column>
				<!-- 下拉类型 -->
				<el-table-column v-else-if="item.type === 'select'" :prop="item.prop" :label="item.label" :key="item.prop" :width="item.width">
					<template #default="scope">
						{{getSelectLabel(scope.row[item.prop],item.prop)}}
					</template>
				</el-table-column>
				<el-table-column v-else :prop="item.prop" :label="item.label" :width="item.width" min-width="160" :key="item.prop" :fixed="item.fixed" :show-overflow-tooltip="item.showToolTip ? item.showToolTip : true">
					<template #default="scope">
						<!-- 自定义具名插槽 -->
						<slot v-if="item.slot" :name="item.prop" :value="scope.row[item.prop]" :row="scope.row" />
						<span v-else>{{ scope.row[item.prop] || "-" }}</span>
					</template>
				</el-table-column>
			</template>
		</el-table>
	</div>
</template>

<script>
import { mapGetters } from 'vuex'	
export default {
	name: 'orderTable',

	components: {},
	computed: {
		...mapGetters(['lan']),
		isCommon() {
			// 是否是普通用户
			return true
		},
	},
	data() {
		return {}
	},

	props: {
		formName: {
			// 表单名称
			type: String,
			default: '',
		},
		tableHeaders: Array,
		tableData: Array,
		handles: Array,
		tableObj: {
			// 表格双向绑定数据
			type: Object,
			default: () => {},
		},
		tableHeight: {
			// 表格高度
			type: Number,
		},
		loading: {
			// 数据加载loading
			type: Boolean,
			default: false,
		},
		orderList: {
			// 表格新增时的列表数据，这里是用作将下拉框的value值回显成对应的label值
			type: Array,
			default: () => [],
		},
		rowKey: {
			type: String,
		},
		treeProps: {
			type: Object,
		},
	},

	methods: {
		rowStyle(){
			return { cursor: 'pointer' }
		},
		/**
		 * 表格按钮操作
		 */
		handleClickBtn(type, row) {
			this.$emit('handleClickBtn', type, row)
		},

		handleRowClick(row){
			this.$emit('handleRowClick', row)
		},

		// 选择框
		handleSelectionChange(list) {
			this.tableObj.selectList = list
			// list.map((item) => {
			// 	return item.id
			// }) || []
		},
		// 将下拉框的value值转化成对应的label值
		getSelectLabel(val, attrtype) {
			
			let options = this.tableHeaders.find((item) => {
				return item.prop === attrtype
			}).options
			let dict = options.find((option) => {
				return option.id == val
			})

			if(attrtype === 'type' && dict){
				return dict.name
			}
			if((attrtype === 'sensorType' || attrtype === 'dataPointType') && dict){
				return  this.lan == 'en' ? dict.value : dict.name
			}else{
				return dict ? dict.value : ''
			}
			
		},
	},
}
</script>

<style lang="scss" scoped>
.orderTable {
	overflow: auto;
	flex: 1;
	background-color: #fff;
	box-sizing: border-box;
	.is-link {
		cursor: pointer;
		color: #409eff;
		margin: 0 2px;
	}
	.table-btn {
		display: inline-block;
	}
	.table-img {
		display: flex;
		align-items: center;
		justify-content: center;
	}
	.table__img {
		::v-deep img {
			width: 50px;
			height: 30px;
		}
	}
}
</style>
