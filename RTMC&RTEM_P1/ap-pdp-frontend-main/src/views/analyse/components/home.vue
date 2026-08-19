<!-- 设备分析 -->
<template>
    <div class="rtmc" v-loading="loading">
				<el-form :inline="true" class="demo-form-inline">
					<el-form-item>
						<el-input v-model="search" type="input" placeholder="关键字模糊搜索" style="width: 300px" />
					</el-form-item>
				</el-form>
        <div class="main">
            <div class="collect-area" v-if="collects.length > 0">
							<draggable class="collect-area-drag" :animation="200" handle=".card-item" item-key="favoriteNo" group="collectcards" @end="onCollectSort">
								<div class="card-item" v-for="item in collects" @click.stop="linkTo(item)" :key="item.favoriteNo">
									<div class="card-top">
										<div class="title-area">
											<div class="icon">
												<img src="@/assets/analyse/goodyear.png" width="48px" alt="" />
											</div>
											<div class="title" :class="{ 'en': lan == 'en' }">
												{{ lan == 'en'? item.enName:item.name }}
											</div>
										</div>
										<div class="star" @click.stop="uncollectItem(item)">
											<img src="@/assets/analyse/starBg.png" alt="" />
										</div>
									</div>
										<div class="card-main">
											<div class="content">
												{{ lan == 'en'? item.enContent:item.content }}
											</div>
										</div>
									</div>
                </draggable>
            </div>
            <div class="normal-area" v-if="normals.length > 0">
                <draggable class="normal-area-drag" v-model="normals" :animation="200" handle=".card-item" group="normalcards" @end="onNormalSort">
                    <div class="card-item" v-for="item in normals" @click.stop="linkTo(item)" :key="item.favoriteNo">
                        <div class="card-top">
                            <div class="title-area">
                                <div class="icon">
                                    <img src="@/assets/analyse/goodyear.png" width="48px" alt="" />
                                </div>
                                <div class="title" :class="{ 'en': lan == 'en' }">
                                    {{ lan == 'en'? item.enName:item.name }}
                                </div>
                            </div>
                            <div class="star" @click.stop="collectItem(item)">
                                <img src="@/assets/analyse/noStar.png" alt="" />
                            </div>
                        </div>
                        <div class="card-main">
                            <div class="content">
                                {{ lan == 'en'? item.enContent:item.content }}
                            </div>
                        </div>
                    </div>
                </draggable>
            </div>
        </div>
    </div>
</template>
<script>
import { getDictList } from '@/api/system'
import { getFavoriteList, addFavorite, updateFavorite, saveFavorite } from '@/api/analyse'
import { mapGetters } from 'vuex'
import draggable from 'vuedraggable'
export default {
	name: 'RTMC',
	components: {
		draggable,
	},
  props: {
    allList: {
      type: Array,
      default: () => [],
    },
    domain: {
      type: String,
      default: 'RTEM',
    },
  },
	data() {
		return {
			search: '',
			loading: false,
			dataPointTypeOptins: [], // 采集点类型
      collectList: [],
      normalList: [],
      baseUrl: null
		}
	},

	computed: {
    ...mapGetters(['lan', 'userId']),
		collects: function() {
			if(this.search){
				return this.collectList.filter((item) => {
					return (item.name.indexOf(this.search) > -1 || item.content.indexOf(this.search) > -1)
				})
			}else{
				return this.collectList
			}
		},
		normals: function() {
			if(this.search){
				return this.normalList.filter((item) => {
					return item.name.indexOf(this.search) > -1
				})
			}else{
				return this.normalList
			}
		}
  },

	mounted() {
		this.getOptions()
		this.getFavorite()
		this.baseUrl = window.location.href.split('#')[0]
	},

	methods: {
		// 更新收藏列表的sort值
    updateCollectSort() {
      this.collectList.forEach((item, index) => {
        item.sort = index
      })
    },

		// 更新非收藏列表的sort值
    updateNormalSort() {
      this.normalList.forEach((item, index) => {
        item.sort = index
      })
    },

		onCollectSort(evt) {
			const { newIndex, oldIndex } = evt
			const newArray = [...this.collectList];
			const item = newArray.splice(oldIndex, 1)[0];
			newArray.splice(newIndex, 0, item);
			this.collectList = newArray;
			this.updateCollectSort()

			// 拖拽后可调用接口保存排序
			// 存在ID调用修改接口，不存在调用新增接口
			const updateList = this.collectList.filter((item) => item.id)
			const addList = this.collectList.filter((item) => !item.id)
			updateFavorite(updateList).then((res) => {
				saveFavorite(addList).then((res) => {
					this.$message.success('保存成功')
				})
			})

			
		},

		onNormalSort(evt) {
			const { newIndex, oldIndex } = evt
			const newArray = [...this.normalList];
			const item = newArray.splice(oldIndex, 1)[0];
			newArray.splice(newIndex, 0, item);
			this.normalList = newArray;
			this.updateNormalSort()
			
			// 拖拽后可调用接口保存排序
			// 存在ID调用修改接口，不存在调用新增接口
			const updateList = this.normalList.filter((item) => item.id)
			const addList = this.normalList.filter((item) => !item.id)
			updateFavorite(updateList).then((res) => {
				saveFavorite(addList).then((res) => {
					this.$message.success('保存成功')
				})
			})
		},

		getFavorite() {
			this.loading = true
			getFavoriteList({
				userId: this.userId
			}).then((res) => {
				this.initData(res.data)
			}).catch(()=>{
        this.loading = false
      })
		},

		initData (data) {
			this.loading = false
			this.normalList = []
			this.collectList = []
			
			// 根据接口更新allLIst数据
			this.allList.forEach(favorite => {
				favorite.isFavorite = '0'
				data.forEach((item) => {
          if(!favorite.userId){
            favorite.userId = this.userId
          }
				  if(favorite.favoriteNo == item.favoriteNo){
            favorite.id = item.id
            favorite.sort = item.sort
						if(item.isFavorite == 1){
							favorite.isFavorite = '1'
						}
					}
				})
			})

			// 分离收藏和未收藏
			this.allList.forEach(item => {
				if(item.isFavorite == '1'){
					this.collectList.push(item)
				}else{
					this.normalList.push(item)
				}
			})
			this.collectList.sort((a, b) => a.sort - b.sort)
			this.normalList.sort((a, b) => a.sort - b.sort)
		},

		linkTo(item) {

      if(item.url){
        this.$router.push({
					path: `/analyse/${this.domain}/detail`,
					query: {
						baseUrl: this.baseUrl,
						url: JSON.stringify(item.url),
            favoriteNo: item.favoriteNo,
						name: this.lan === 'en' ? item.enName : item.name
					},
				})
      }else{
        this.$router.push({
          path: item.path
        })
      }
		},

		// 获取字典数据
		getOptions() {
			getDictList({
				type: 'data_point_type',
				current: 1,
				size: -1,
			}).then((res) => {
				this.dataPointTypeOptins = res.data.records
			})
		},

		// 收藏
		collectItem(item) {
			if(item.id){
				updateFavorite([{
          id: item.id,
					isFavorite: 1,
					favoriteNo: item.favoriteNo,
          userId: this.userId,
					sort: this.collectList.length
				}]).then((res) => {
					this.$message({
						message: '已添加到收藏',
						type: 'success',
					})
					this.getFavorite()
				})
			}else{
				addFavorite({
					isFavorite: 1,
					favoriteNo: item.favoriteNo,
					userId: this.userId,
					sort: this.collectList.length
				}).then((res) => {
					this.$message({
						message: '已添加到收藏',
						type: 'success',
					})
					this.getFavorite()
				})
			}
		},

		// 取消收藏
		uncollectItem(item) {
			updateFavorite([{
				id: item.id,
				isFavorite: 0,
				favoriteNo: item.favoriteNo,
				userId: this.userId,
				sort: this.normalList.length
			}]).then((res) => {
				this.$message({
					message: '已取消收藏',
				})
				this.getFavorite()
			})
		},

		doFavorite(type, item) {
			if (type === 'add') {
				const index = this.normalList.findIndex(
					(i) => i.favoriteNo === item.favoriteNo
				)
				if (index !== -1) {
					const [collectedItem] = this.normalList.splice(index, 1)
					this.collectList.push(collectedItem)
				}
			} else {
				const index = this.collectList.findIndex(
					(i) => i.favoriteNo === item.favoriteNo
				)
				if (index !== -1) {
					const [uncollectedItem] = this.collectList.splice(index, 1)
					this.normalList.push(uncollectedItem)
				}
			}
		},
	},
}
</script>
<style lang="scss" scoped>
.rtmc {
	width: 100%;
	height: calc(100vh - 100px);
}
.header {
	width: 100%;
	height: 88px;
	background: #fff;
	border-radius: 10px;
	margin-bottom: 24px;
	padding: 18px 24px 0;
	display: flex;
	align-items: center;
}
.main {
	width: 100%;
	height: calc(100% - 88px - 24px);
	border-radius: 10px;
	.collect-area {
		width: 100%;
		height: auto;
		margin-bottom: 24px;
		background: #fff;
		border-radius: 10px;
		padding: 20px 10px 0;
		display: flex;
		flex-wrap: wrap;
		justify-content: flex-start;
		flex-direction: row;
		.collect-area-drag{
			display: flex;
			flex-direction: row;
			justify-content: flex-start;
			flex-wrap: wrap;
		}
	}
	.card-item {
		padding: 20px;
		width: calc((100vw - 360px) / 3);
		height: 220px;
		margin: 0 10px 20px;
		box-shadow: 0px 0px 4px 1px rgba(0, 78, 168, 0.15);
		border-radius: 8px 8px 8px 8px;
		.card-top {
			display: flex;
			flex-direction: row;
			justify-content: space-between;
			font-weight: 600;
			font-size: 16px;
			color: #141522;
			line-height: 27px;
			text-align: left;
			font-style: normal;
			.title-area {
				display: flex;
				flex-direction: row;
				img {
					margin-right: 10px;
				}
				.title{
					font-family: 'Barlow-SemiBold', Arial, Helvetica, sans-serif;
          line-height: 48px;
          &.en{
            line-height: 24px;
          }
        }
			}
		}
		.content {
			font-family: 'Barlow-Regular', Arial, Helvetica, sans-serif;
			font-weight: 400;
			font-size: 14px;
			color: #333333;
			line-height: 28px;
			text-align: left;
			font-style: normal;
		}
		.card-main {
			margin-top: 10px;
		}
	}
	.card-item:hover {
		transition: all 0.3s ease;
		transform: scale(1.005);
		box-shadow: 0px 0px 15px rgba(0, 78, 168, 0.25);
		z-index: 10;
	}
	.normal-area {
		height: auto;
		margin-bottom: 24px;
		background: #fff;
		border-radius: 10px;
		padding: 20px;
		.normal-area-drag{
			display: flex;
			flex-direction: row;
			justify-content: flex-start;
			flex-wrap: wrap;
		}
		.title{
			line-height: 48px;
			&.en{
				line-height: 24px;
			}
		}
	}
}
</style>
