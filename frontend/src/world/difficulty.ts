import { useAuthStore } from '../stores/auth'

/** The learner chooses one of these before every conversation. C1 stands for everything from there on. */
export const DIFFICULTIES = ['A1', 'A2', 'B1', 'B2', 'C1'] as const

export const ABOUT: Record<string, string> = {
  A1: '入门：很短的句子，一次只问一件事',
  A2: '基础：日常短句，没听懂会换个说法',
  B1: '进阶：会问“为什么”，要说出理由',
  B2: '熟练：会追问、会怀疑，还有小意外',
  C1: '精通：说法地道，会反驳，不能靠例句',
}

/** How fast the browser reads at each level. */
export const SPEED: Record<string, number> = { A1: 0.85, A2: 0.9, B1: 0.95, B2: 1, C1: 1 }

/** The learner's own choice comes first, then the level test, then the one from the introduction, then what the scenario suggests. */
export function usualDifficulty(suggested: string) {
  const auth = useAuthStore()
  return auth.practiceLevel || auth.level || auth.startLevel || (suggested === 'C2' ? 'C1' : suggested)
}

export const harderThan = (level: string) => DIFFICULTIES[(DIFFICULTIES as readonly string[]).indexOf(level) + 1]
