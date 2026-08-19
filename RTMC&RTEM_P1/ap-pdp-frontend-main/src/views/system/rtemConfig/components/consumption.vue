<template>
  <div class="xiot-container">
    <el-card>
      <div class="title">能耗预估值与系数设置</div>
      <el-table :data="energyList" style="width: 100%; margin-top: 20px;">
        <el-table-column prop="name" label="类别" width="120"></el-table-column>
        <el-table-column label="预估消耗值">
          <template slot-scope="scope">
            <el-input v-model="scope.row.consumption" placeholder="请输入预估值" size="small" />
          </template>
        </el-table-column>
        <el-table-column label="消耗系数">
          <template slot-scope="scope">
            <el-input v-model="scope.row.coefficient" placeholder="请输入系数" size="small" />
          </template>
        </el-table-column>
      </el-table>
      <div style="text-align:right;margin-top:20px;">
        <el-button type="primary" @click="save">保存</el-button>
      </div>
    </el-card>
  </div>
</template>

<script>
import { energyConsumptionPage, energyConsumptionAdd } from '@/api/config/rtem'
export default {
  data() {
    return {
      energyList: []
    }
  },

  created() {
    this.getEneryList()
  },

  methods: {

    getName(type){
      if(type==1){
        return '电力'
      }else if(type==2){
        return '蒸汽'
      }else{
        return '压缩空气'
      }
    },

    getEneryList(){
      energyConsumptionPage().then(res => {
        const energyList = res.data.records
        energyList.forEach(item => {
          item.name = this.getName(item.type)
        })
        this.energyList = energyList
      })
    },

    save() {
      this.energyList.forEach(async item=>{
        await energyConsumptionAdd(item)
      })

      this.$message.success('保存成功')
    }
  }
}
</script>

<style scoped>
.title {
  font-size: 18px;
  font-weight: bold;
  margin-bottom: 10px;
}
</style>