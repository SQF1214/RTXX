<!-- 能耗分析 -->
<template>
  <home v-if="allList.length" :allList="allList" :domain="'RTEM'" />
</template>
<script>
import home from './components/home.vue'
import { getAnalyseList } from '@/api/analyse'
export default {
  name: 'RTEM',
  components: {
    home
  },
  data() {
    return {
      allList: []
    }
  },

  created() {	
		this.getAnalyseList()
	},

	methods: {
		// 获取分析列表
		getAnalyseList() {
			getAnalyseList(1, -1, {
				module: 'rtem'
			}).then(res => {
        if(!res.data?.records?.length) return
				let list = res.data.records.filter(item => item.module == 'rtem')
				if(list.length > 0){
					this.allList = []
					list.forEach(item=>{
						if(item.type == 1){
							this.allList.push({
								favoriteNo: item.favoriteNo,
								name: item.name,
								content: item.content,
								enName: item.enName,
								enContent: item.enContent,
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