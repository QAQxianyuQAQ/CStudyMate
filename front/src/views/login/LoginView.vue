<script setup lang="ts">
import { reactive } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage } from 'element-plus';
import { Lock, User } from '@element-plus/icons-vue';
import { useAuthStore } from '@/stores/auth';
import { getRequestErrorMessage } from '@/api/request';

const router = useRouter();
const route = useRoute();
const authStore = useAuthStore();

const form = reactive({
  username: '',
  password: '',
  rememberMe: true
});

async function submit() {
  if (!form.username || !form.password) {
    ElMessage.warning('请输入用户名和密码');
    return;
  }
  try {
    await authStore.login(form);
    ElMessage.success('登录成功');
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/dashboard';
    router.replace(redirect);
  } catch (error) {
    ElMessage.error(getRequestErrorMessage(error, '登录失败，请检查用户名和密码'));
  }
}
</script>

<template>
  <main class="login-page">
    <section class="login-brand">
      <div class="brand-copy">
        <div class="brand-mark">C</div>
        <h1>C Study Mate</h1>
        <p>面向 C 语言学习的 AI 学伴系统</p>
      </div>
      <div class="code-preview">
        <div class="code-window-head">
          <span />
          <span />
          <span />
        </div>
        <pre><code>int main() {
    printf("Learn C with AI");
    return 0;
}</code></pre>
      </div>
    </section>

    <section class="login-panel">
      <div class="login-card">
        <h2>登录学习工作台</h2>
        <p>使用系统账号进入完整学习闭环。</p>

        <el-form label-position="top" @submit.prevent="submit">
          <el-form-item label="用户名">
            <el-input v-model="form.username" :prefix-icon="User" placeholder="请输入用户名" />
          </el-form-item>
          <el-form-item label="密码">
            <el-input v-model="form.password" :prefix-icon="Lock" placeholder="请输入密码" show-password />
          </el-form-item>
          <div class="login-options">
            <el-checkbox v-model="form.rememberMe">记住我</el-checkbox>
          </div>
          <el-button
            class="login-button app-primary-gradient"
            type="primary"
            size="large"
            :loading="authStore.loading"
            @click="submit"
          >
            登录
          </el-button>
        </el-form>
      </div>
    </section>
  </main>
</template>

<style scoped>
.login-page {
  display: grid;
  min-height: 100vh;
  grid-template-columns: 1.1fr 0.9fr;
  background: #fff;
}

.login-brand {
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 40px;
  background: linear-gradient(135deg, #123a8c 0%, #0f766e 100%);
  color: #fff;
  padding: 64px;
}

.brand-mark {
  display: grid;
  width: 54px;
  height: 54px;
  place-items: center;
  border: 1px solid rgba(255, 255, 255, 0.45);
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.14);
  font-size: 28px;
  font-weight: 800;
}

.brand-copy h1 {
  margin: 20px 0 8px;
  font-size: 36px;
  line-height: 44px;
}

.brand-copy p {
  margin: 0;
  color: rgba(255, 255, 255, 0.78);
  font-size: 17px;
}

.code-preview {
  max-width: 560px;
  overflow: hidden;
  border: 1px solid rgba(255, 255, 255, 0.18);
  border-radius: 8px;
  background: rgba(16, 24, 40, 0.82);
  box-shadow: 0 24px 60px rgba(15, 23, 42, 0.24);
}

.code-window-head {
  display: flex;
  gap: 8px;
  padding: 12px 14px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);
}

.code-window-head span {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: #93c5fd;
}

.code-window-head span:nth-child(2) {
  background: #facc15;
}

.code-window-head span:nth-child(3) {
  background: #22c55e;
}

.code-preview pre {
  margin: 0;
  padding: 24px;
  color: #e5e7eb;
  font-family: "JetBrains Mono", Consolas, monospace;
  line-height: 24px;
}

.login-panel {
  display: grid;
  place-items: center;
  background: var(--color-bg-page);
  padding: 32px;
}

.login-card {
  width: min(420px, 100%);
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: #fff;
  box-shadow: var(--shadow-card);
  padding: 32px;
}

.login-card h2 {
  margin: 0;
  font-size: 24px;
}

.login-card > p {
  margin: 8px 0 24px;
  color: var(--color-text-secondary);
}

.login-options {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 20px;
  color: var(--color-text-muted);
  font-size: 12px;
}

.login-button {
  width: 100%;
}

@media (max-width: 900px) {
  .login-page {
    grid-template-columns: 1fr;
  }

  .login-brand {
    padding: 32px 24px;
  }

  .brand-copy h1 {
    font-size: 28px;
    line-height: 36px;
  }

  .login-panel {
    padding: 24px;
  }
}
</style>
