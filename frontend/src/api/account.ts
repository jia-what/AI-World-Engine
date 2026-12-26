import { http, type ApiEnvelope } from './http'
import type { Profile } from './management'

export type CodePurpose = 'register' | 'reset'

/** The picture can be answered once. */
export async function getCaptcha() {
  return (await http.get<ApiEnvelope<{ id: string; image: string }>>('/auth/captcha')).data.data
}

/** Resolves to false while the server has no mailbox: the code is in its log then. */
export async function sendCode(purpose: CodePurpose, email: string, captchaId: string, captcha: string) {
  return (await http.post<ApiEnvelope<{ mailed: boolean }>>('/auth/email-code', { purpose, email, captchaId, captcha })).data.data.mailed
}

/** Resolves to the name of the account. */
export async function resetPassword(email: string, code: string, password: string) {
  return (await http.post<ApiEnvelope<{ username: string }>>('/auth/password-reset', { email, code, password })).data.data.username
}

/** For the new address of somebody who is signed in. */
export async function sendAddressCode(email: string) {
  return (await http.post<ApiEnvelope<{ mailed: boolean }>>('/users/me/email-code', { email })).data.data.mailed
}

export async function changeEmail(email: string, code: string, password: string) {
  return (await http.put<ApiEnvelope<Profile>>('/users/me/email', { email, code, password })).data.data
}

/** An older server, or one that does not answer, is taken as open: signing up itself still tells the truth. */
export async function signUpOpen() {
  return http.get<ApiEnvelope<{ signUpOpen: boolean }>>('/auth/options').then((answer) => answer.data.data.signUpOpen, () => true)
}
