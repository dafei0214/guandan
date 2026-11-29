<template>
  <div style="height:100%;display:flex;align-items:center;justify-content:center">
    <el-result icon="warning" title="页面不存在或无权访问" sub-title="请检查地址或联系管理员分配权限">
      <template #extra><el-button type="primary" @click="$router.replace('/')">返回首页</el-button></template>
    </el-result>
  </div>
</template>
