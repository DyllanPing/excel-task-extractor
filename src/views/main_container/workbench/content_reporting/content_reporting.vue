<template>
	<div class="content">
		<el-form :inline="true" :model="formInline" class="demo-form-inline" size="small">
			<el-form-item label="SPID">
				<el-input v-model="formInline.user" placeholder="账号" clearable></el-input>
			</el-form-item>
			<el-form-item label="活动区域">
				  
			</el-form-item>
			<el-form-item label="活动时间">
			</el-form-item>
			<el-form-item>
				<el-button type @click="onSubmit">查询</el-button>
			</el-form-item>
			<el-form-item>
				<el-button type="success" @click="handle_add">新建</el-button>
			</el-form-item>
		</el-form>
	</div>
</template>
<script>

	export default {
		data() {
		      return {
				formInline:{
					user:''
				},
		       
		        value: ''
		      }
		},
		methods:{
			onSubmit:()=>{},
			handle_add:()=>{}
		}
	}
</script>
