<template>
  <form @submit.prevent="save">
    <div class="sheet editor-top">
      <h1>{{ notice ? '编辑公告' : '写公告' }}</h1>
      <el-button :disabled="saving" @click="emit('cancel')">取消</el-button>
      <el-button type="primary" native-type="submit" :loading="saving">{{ later ? '保存，到时间显示' : '保存并显示' }}</el-button>
      <p v-if="error" class="problem" role="alert">{{ error }}</p>
    </div>
    <div class="columns">
      <section class="sheet">
        <label><b>标题</b><input v-model="title" class="toon-field" maxlength="40" :disabled="saving" placeholder="例如：周六晚上暂停使用" /></label>
        <div><b>内容</b><NoticeWriter v-model="body" :disabled="saving" /></div>
        <div class="times">
          <label><b>开始时间</b><input v-model="startsAt" class="toon-field" type="datetime-local" required :disabled="saving" /></label>
          <label><b>结束时间<small>不填就一直显示</small></b><input v-model="endsAt" class="toon-field" type="datetime-local" :disabled="saving" /></label>
        </div>
        <el-checkbox v-model="pinned" :disabled="saving">置顶，排在其他公告前面</el-checkbox>
        <p v-if="notice?.readers" class="note">已经有 {{ notice.readers }} 人看过。改了以后不会再对他们弹出，重要的变化请另写一条。</p>
      </section>
      <aside aria-label="预览">
        <b>学习者看到的样子</b>
        <article class="toon-card">
          <h2>{{ title.trim() || '标题' }}</h2>
          <NoticeText v-if="body.length" :blocks="body" />
          <p v-else class="note">写下内容，这里会一起变。</p>
        </article>
      </aside>
    </div>
  </form>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { saveNotice, type ManagedNotice } from '../../api/notices'
import NoticeText from '../../world/NoticeText.vue'
import NoticeWriter from './NoticeWriter.vue'

/** Without a notice a new one is written. */
const props = defineProps<{ notice: ManagedNotice | null }>()
const emit = defineEmits<{ cancel: []; saved: [] }>()

/** Now, the way the field for a date and time writes it */
const now = () => new Date().toLocaleString('sv').replace(' ', 'T').slice(0, 16)
const title = ref(props.notice?.title ?? '')
const body = ref(props.notice?.body ?? [])
const pinned = ref(props.notice?.pinned ?? false)
const startsAt = ref(props.notice?.startsAt.slice(0, 16) ?? now())
const endsAt = ref(props.notice?.endsAt?.slice(0, 16) ?? '')
const saving = ref(false)
const error = ref('')
const later = computed(() => startsAt.value > now())

async function save() {
  if (saving.value) return
  saving.value = true
  error.value = ''
  try {
    await saveNotice(props.notice?.id ?? null, {
      title: title.value, body: body.value, pinned: pinned.value, startsAt: startsAt.value, endsAt: endsAt.value || null,
    })
    emit('saved')
  } catch (failure) {
    error.value = failure instanceof Error ? failure.message : '公告保存失败'
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
.columns { display: grid; grid-template-columns: minmax(0, 1.5fr) minmax(0, 1fr); align-items: start; gap: 26px }
section { display: grid; gap: 18px; padding: 18px 20px 20px }
section b, aside > b { display: block; margin-bottom: 6px; font-weight: 900 }
small { margin-left: 10px; font-size: 15px; font-weight: 700; color: var(--soft) }
.times { display: grid; grid-template-columns: 1fr 1fr; gap: 14px 18px }
.el-checkbox { --el-checkbox-input-border: 2px solid var(--ink); justify-self: start; font-weight: 900 }
.el-checkbox :deep(.el-checkbox__label) { font-size: 17px }
.note { margin: 0; font-size: 16px; color: var(--soft) }
aside { position: sticky; top: 92px }
article { padding: 24px 28px 28px }
h2 { margin: 0 0 8px; font-size: 24px; font-weight: 900; line-height: 1.35; overflow-wrap: anywhere }
@media (max-width: 1000px) { .columns { grid-template-columns: 1fr } aside { position: static } }
@media (max-width: 760px) { section { padding: 14px } .times { grid-template-columns: 1fr } }
</style>
