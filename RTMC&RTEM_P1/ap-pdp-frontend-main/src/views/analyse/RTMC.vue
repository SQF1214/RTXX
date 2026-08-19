<!-- 设备分析 -->
<template>
  <home v-if="allList.length" :allList="allList" :domain="'RTMC'" />
</template>
<script>
import { getAnalyseList } from '@/api/analyse'
import home from './components/home.vue'
export default {
	name: 'RTMC',
	components: {
    home
  },
	data() {
		return {
			allList: [], // 正常点列表
		}
	},

	created() {	
		this.getAnalyseList()
	},
	methods: {
		// 获取分析列表
		getAnalyseList() {
			getAnalyseList(1, -1, {
				module: 'rtmc'
			}).then(res => {
				if(!res.data?.records?.length) return
				let list = res.data.records.filter(item => item.module == 'rtmc')
				if(list.length > 0){
					this.allList = []
					list.forEach(item=>{
						if(item.type == 1){
							this.allList.push({
								favoriteNo: item.favoriteNo,
								name: item.name,
								enName: item.enName,
								enContent: item.enContent,
								content: item.content,
								path: item.path
							})
						}else{
							this.allList.push({
								favoriteNo: item.favoriteNo,
								name: item.name,
								content: item.content,
								enName: item.enName,
								enContent: item.enContent,
								url: {
									'zh': item.zhUrl,
									'en': item.enUrl
								}
							})
						}
					})
				}
				
			})
		}
	}
}
</script>