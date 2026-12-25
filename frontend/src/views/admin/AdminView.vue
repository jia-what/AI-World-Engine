<template>
  <section class="page-card">
    <h1 class="page-title">后台管理</h1>
    <nav class="admin-nav" aria-label="后台管理">
      <RouterLink to="/admin/scenarios">情景管理</RouterLink>
      <RouterLink to="/admin/paths">路线管理</RouterLink>
      <RouterLink to="/admin/users">用户管理</RouterLink>
      <RouterLink to="/admin/stats">数据统计</RouterLink>
    </nav>
    <RouterView />
  </section>
</template>

<style scoped>
.admin-nav {
  display: flex;
  gap: 18px;
  margin: 16px 0 20px;
  border-bottom: 1px solid #dbe6f0;
}

.admin-nav a {
  padding: 8px 4px 10px;
  color: #486078;
  text-decoration: none;
  border-bottom: 2px solid transparent;
}

.admin-nav a.router-link-active {
  color: #17365d;
  border-color: #386792;
  font-weight: 600;
}
</style>
