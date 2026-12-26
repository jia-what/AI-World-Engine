<template>
  <ScenePage room="room-gate" title="个人资料" lead="一封写给自己的信">
    <div class="garden">
      <p v-if="loading" class="toon-panel" role="status">邮差正在路上…</p>
      <section v-else-if="!profile || !draft" class="toon-card lost">
        <p role="alert">{{ error }}</p>
        <button type="button" class="toon-key" @click="load">重新加载</button>
      </section>
      <form v-else class="letter" :class="{ away: posting }" @submit.prevent="save">
        <div class="inside">
          <div class="corner" aria-hidden="true">
            <svg class="mark" viewBox="0 0 230 120"><g fill="none" stroke="#2c4a63" stroke-width="3.5"><circle cx="58" cy="60" r="50" /><circle cx="58" cy="60" r="35" stroke-width="2" /><path v-for="y in 5" :key="y" :d="`M112 ${y * 18 + 6}q16-12 32 0t32 0t32 0`" /></g>
              <text x="58" y="57">{{ joined.year }}</text><text x="58" y="76">{{ joined.day }}</text></svg>
            <span class="postage"><Transition name="stick"><img :key="draft.stamp" :src="stampPicture(draft.stamp)" alt="" /></Transition><b>{{ profile.role === 'admin' ? '管理员' : '学习者' }}</b></span>
          </div>
          <p class="to">收信人</p>
          <h2>{{ profile.username }}</h2>
          <dl>
            <div><dt>水平</dt><dd>{{ auth.level || '还没测' }}<RouterLink to="/level-test">{{ auth.level ? '再测一次' : '去测一测' }}</RouterLink></dd></div>
            <div><dt>学习</dt><dd>{{ today ? `${today.studyDays} 天` : '—' }}</dd></div>
            <div><dt>注册于</dt><dd>{{ new Date(profile.createdAt).toLocaleDateString('zh-CN') }}</dd></div>
          </dl>

          <div class="halves">
            <fieldset>
              <legend>每天的目标</legend>
              <div v-for="goal in GOALS" :key="goal.key" class="goal">
                <span>{{ goal.name }}<small>{{ today ? `今天 ${goal.done(today)} ${goal.unit}` : '' }}</small></span>
                <div role="group" :aria-label="`每天${goal.name}目标`">
                  <button type="button" :aria-label="`${goal.name}减少 5 ${goal.unit}`" :disabled="saving || draft[goal.key] <= STEP" @click="change(goal.key, -STEP)">−</button>
                  <output><b>{{ draft[goal.key] }}</b> {{ goal.unit }}</output>
                  <button type="button" :aria-label="`${goal.name}增加 5 ${goal.unit}`" :disabled="saving || draft[goal.key] >= goal.most" @click="change(goal.key, STEP)">＋</button>
                </div>
              </div>
            </fieldset>
            <fieldset>
              <legend>换一张邮票</legend>
              <div class="sheet">
                <label v-for="(name, key) in STAMPS" :key="key" :title="name">
                  <input v-model="draft.stamp" type="radio" name="stamp" :value="key" :disabled="saving" :aria-label="name" @change="clearStatus" /><img :src="stampPicture(key)" alt="" />
                </label>
              </div>
            </fieldset>
          </div>

          <label class="mail" for="profile-email">邮箱</label>
          <input id="profile-email" v-model="draft.email" class="line" type="email" autocomplete="email" maxlength="128" :readonly="saving" placeholder="可以不填" @input="clearStatus" />
          <div class="end">
            <button type="button" class="toon-link" @click="changing = true">修改密码</button>
            <p :class="{ bad: error }" role="status">{{ error || (saved ? '个人资料已保存。' : changed ? '改好了就寄出去' : '') }}</p>
            <button type="submit" class="toon-key is-go" :disabled="saving || !changed">{{ saving ? '正在寄…' : '保存修改' }}</button>
          </div>
        </div>
      </form>
      <img class="box" :src="picture('mailbox')" alt="" draggable="false" />
    </div>
    <PasswordDialog v-if="changing" @close="changing = false" />
  </ScenePage>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { getToday, type Today } from '../../api/analytics'
import { getLevelOverview } from '../../api/levelTest'
import { getProfile, updateProfile, type Profile } from '../../api/management'
import { useAuthStore } from '../../stores/auth'
import { picture } from '../../world/pictures'
import ScenePage from '../../world/ScenePage.vue'
import { STAMPS, stampPicture } from '../../world/stamps'
import PasswordDialog from './PasswordDialog.vue'

const STEP = 5
const GOALS = [
  { key: 'dailyTurns', name: '情景对话', unit: '轮', most: 50, done: (of: Today) => of.turns },
  { key: 'dailyReviews', name: '复习', unit: '项', most: 100, done: (of: Today) => of.reviews },
] as const

const auth = useAuthStore()
const profile = ref<Profile | null>(null)
type Draft = { email: string; stamp: string; dailyTurns: number; dailyReviews: number }
const draft = ref<Draft | null>(null)
const today = ref<Today | null>(null)
const loading = ref(true)
const saving = ref(false)
const saved = ref(false)
const posting = ref(false)
const changing = ref(false)
const error = ref('')
const draftOf = (of: Profile): Draft => ({ email: of.email ?? '', stamp: of.stamp, dailyTurns: of.dailyTurns, dailyReviews: of.dailyReviews })
const changed = computed(() => Boolean(profile.value && draft.value
  && JSON.stringify({ ...draft.value, email: draft.value.email.trim() }) !== JSON.stringify(draftOf(profile.value))))
const joined = computed(() => {
  const date = new Date(profile.value?.createdAt ?? '')
  return { year: date.getFullYear(), day: `${date.getMonth() + 1}.${date.getDate()}` }
})

onMounted(load)

function clearStatus() {
  saved.value = false
  error.value = ''
}

function change(key: 'dailyTurns' | 'dailyReviews', by: number) {
  clearStatus()
  draft.value![key] += by
}

async function load() {
  clearStatus()
  loading.value = true
  // The letter can be read and changed without these two.
  void getToday().then((data) => { today.value = data }, () => {})
  void getLevelOverview().then((data) => { auth.level = data.latest?.level ?? '' }, () => {})
  try {
    profile.value = await getProfile()
    draft.value = draftOf(profile.value)
    auth.wear(profile.value.stamp)
  } catch (failure) {
    error.value = failure instanceof Error ? failure.message : '个人资料加载失败'
  } finally {
    loading.value = false
  }
}

async function save() {
  if (saving.value || !changed.value || !draft.value) return
  clearStatus()
  saving.value = true
  try {
    const next = await updateProfile({ ...draft.value, email: draft.value.email.trim() || null })
    // Into the box it goes, and back with the changes on it.
    if (!window.matchMedia('(prefers-reduced-motion: reduce)').matches) {
      posting.value = true
      await new Promise((resolve) => setTimeout(resolve, 800))
      posting.value = false
    }
    profile.value = next
    draft.value = draftOf(next)
    auth.wear(next.stamp)
    saved.value = true
  } catch (failure) {
    error.value = failure instanceof Error ? failure.message : '个人资料保存失败'
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
.garden { position: relative; flex: 1; display: grid; place-items: center; width: min(1220px, 100%); margin: 0 auto; padding: 14px 250px 0 0 }
.box { position: absolute; right: 0; bottom: -20px; width: 270px; pointer-events: none }
.lost { width: min(440px, 100%); padding: 26px 32px 34px; text-align: center }
.lost p { font-size: 19px }

/* Airmail border around the sheet */
.letter { position: relative; z-index: 1; width: min(880px, 100%); padding: 15px; background: repeating-linear-gradient(-55deg, #c9452d 0 22px, #fffaf0 22px 44px, #2c6690 44px 66px, #fffaf0 66px 88px); border: 4px solid var(--ink); border-radius: 12px 14px 11px 13px; box-shadow: 0 7px 0 var(--ink), 0 22px 34px #2b1f1859; transition: transform 0.7s cubic-bezier(0.5, -0.3, 0.6, 1), opacity 0.25s }
.away { opacity: 0; transform: translate(580px, 60px) rotate(16deg) scale(0.12); transition-delay: 0s, 0.5s }
.inside { position: relative; padding: 20px 34px 26px; background: #fffaf0 var(--paper); background-blend-mode: multiply; border: 2px solid #2b1f1840; border-radius: 5px }
.corner { position: absolute; right: 24px; top: 18px; display: flex }
.postage { position: relative; display: block; width: 128px; padding: 8px 8px 28px; background: #fffdf6; border: 2.5px solid var(--ink); border-radius: 4px; outline: 5px dotted #fffdf6; outline-offset: -1px; transform: rotate(2deg) }
.postage img { display: block; width: 100%; height: 82px; object-fit: cover }
.postage b { position: absolute; left: 0; right: 0; bottom: 2px; font-size: 15px; text-align: center }
.stick-enter-active { transition: transform 0.35s cubic-bezier(0.2, 1.8, 0.4, 1) }
.stick-enter-from { transform: scale(1.25) }
.stick-leave-active { display: none !important }
.mark { position: absolute; right: 78px; top: 4px; z-index: 1; width: 190px; opacity: 0.72; transform: rotate(-9deg); mix-blend-mode: multiply }
.mark text { font-size: 19px; font-weight: 900; text-anchor: middle; fill: #2c4a63 }
.to { margin: 0; font-size: 16px; color: var(--soft) }
h2 { max-width: calc(100% - 290px); margin: 0; font-size: 34px; line-height: 1.25; font-weight: 900; overflow-wrap: anywhere }
dl { display: flex; flex-wrap: wrap; gap: 4px 28px; max-width: calc(100% - 150px); margin: 12px 0 18px }
dl div { display: flex; align-items: baseline; gap: 8px }
dt { font-size: 16px; color: var(--soft) }
dd { margin: 0; font-size: 19px; font-weight: 900 }
dd a { margin-left: 8px; font-size: 16px; color: #1f5075; text-decoration: underline; text-underline-offset: 3px }

.halves { display: grid; grid-template-columns: 1fr 1fr; gap: 34px; padding: 14px 0 16px; border: dashed #c4ac7e; border-width: 2px 0 }
fieldset { min-width: 0; margin: 0; padding: 0; border: 0 }
legend { padding: 0; font-size: 19px; font-weight: 900 }
.goal { display: flex; align-items: center; justify-content: space-between; gap: 10px; margin-top: 8px; font-size: 18px }
.goal small { display: block; min-height: 20px; font-size: 15px; line-height: 20px; color: var(--soft) }
.goal div { flex: none; display: flex; align-items: center; background: #fffaf0; border: 3px solid var(--ink); border-radius: 15px 13px 16px 12px; overflow: hidden }
.goal button { width: 44px; height: 42px; font-size: 24px; font-weight: 900; line-height: 1; background: var(--yellow) }
.goal button:hover:not(:disabled) { filter: brightness(1.05) }
.goal button:active:not(:disabled) { filter: brightness(0.92) }
.goal button:disabled { color: #8d7c66; background: #e6dcc4 }
.goal output { width: 84px; font-size: 16px; text-align: center }
.goal b { font-size: 22px; font-weight: 900 }
.sheet { display: grid; grid-template-columns: repeat(4, 1fr); gap: 9px; margin-top: 10px }
.sheet label { position: relative; cursor: pointer }
.sheet input { position: absolute; inset: 0; width: 100%; height: 100%; margin: 0; opacity: 0; cursor: pointer }
.sheet img { display: block; width: 100%; aspect-ratio: 4 / 3; object-fit: cover; border: 3px solid var(--ink); border-radius: 8px; transition: transform 0.25s cubic-bezier(0.2, 2.2, 0.4, 1) }
.sheet label:hover img { transform: translateY(-3px) }
.sheet :checked + img { border-color: var(--red); outline: 3px solid var(--red); transform: rotate(-2deg) }
.sheet :focus-visible + img { box-shadow: 0 0 0 7px #1f5075 }

.mail { display: block; margin-top: 14px; font-size: 17px; color: var(--soft) }
.line { width: 100%; height: 46px; padding: 0 6px; font: inherit; font-size: 21px; color: var(--ink); background: #f6e3ae4d; border: 0; border-bottom: 3px solid var(--ink); border-radius: 6px 6px 0 0 }
.line:focus { background: #f6e3ae99; outline: 3px solid var(--blue) }
.line::placeholder { color: #7d6b58; opacity: 1 }
.end { display: flex; align-items: center; justify-content: space-between; gap: 18px; margin-top: 18px }
.end p { flex: 1; margin: 0; font-size: 18px; font-weight: 900; text-align: right; color: #3f6d27 }
.end .bad { color: #a03325 }
.end .toon-link { padding: 8px 16px; font-size: 17px }
.end .toon-key { flex: none; width: 200px; height: 54px }

@media (max-width: 1100px) {
  .garden { padding: 10px 0 0 }
  .box { display: none }
  .away { transform: translate(0, -420px) rotate(-8deg) scale(0.3) }
}
@media (max-width: 760px) {
  .letter { padding: 11px }
  .inside { padding: 14px 16px 22px }
  .to { display: none }
  .corner { right: 14px; top: 14px }
  .postage { width: 98px }
  .postage img { height: 60px }
  .mark { right: 60px; width: 150px }
  h2 { max-width: none; margin-top: 108px; font-size: 27px }
  dl { max-width: none; gap: 4px 20px; margin: 8px 0 14px }
  .halves { grid-template-columns: minmax(0, 1fr); gap: 18px }
  .line { font-size: 19px }
  .end { flex-wrap: wrap; gap: 12px }
  .end p { font-size: 17px }
  .end .toon-key { width: 100% }
}
@media (prefers-reduced-motion: reduce) { .letter, .sheet img, .stick-enter-active { transition: none } }
</style>
